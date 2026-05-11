package com.mrms.bl.service;

import com.mrms.bl.entity.*;
import com.mrms.bl.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class FundRequestService {

    @Autowired private FundRequestRepository fundRequestRepo;
    @Autowired private FundRequestAuditRepository auditRepo;
    @Autowired private FundRequestHistoryRepository historyRepo;
    @Autowired private FundRequestDocumentRepository documentRepo;
    @Autowired private BudgetRepository budgetRepo;

    @PersistenceContext
    private EntityManager entityManager;

    private final String UPLOAD_DIR = "uploads/fund_requests/";

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private String generateRequestNumber() {
        long count = fundRequestRepo.count() + 1;
        int year = Year.now().getValue();
        return String.format("FR-%d-%05d", year, count);
    }

    private void addAuditTrail(Integer frId, String action, String oldStatus, String newStatus, Integer userId, String notes) {
        FundRequestAudit audit = new FundRequestAudit();
        audit.setFundRequestId(frId);
        audit.setAction(action);
        audit.setPreviousStatus(oldStatus);
        audit.setNewStatus(newStatus);
        audit.setPerformedBy(userId);
        audit.setNotes(notes);
        auditRepo.save(audit);
    }

    private void addHistory(Integer frId, String action, String field, String oldVal, String newVal, Integer userId, String notes) {
        FundRequestHistory history = new FundRequestHistory();
        history.setFundRequestId(frId);
        history.setAction(action);
        history.setFieldChanged(field);
        history.setOldValue(oldVal);
        history.setNewValue(newVal);
        history.setPerformedBy(userId);
        history.setNotes(notes);
        historyRepo.save(history);
    }

    // ==========================================
    // CORE LOGIC
    // ==========================================

    public List<FundRequest> getFundRequests(String role, String status, Integer deptId) {
        StringBuilder jpql = new StringBuilder("SELECT fr FROM FundRequest fr WHERE 1=1 ");

        if (role.equals("finance")) {
            jpql.append(" AND fr.status IN ('pending', 'submitted', 'approved', 'rejected') ");
        } else if (role.equals("provider")) {
            jpql.append(" AND 1=0 "); // Providers see nothing directly
        }

        if (status != null) jpql.append(" AND fr.status = '").append(status).append("' ");
        if (deptId != null) jpql.append(" AND fr.departmentId = ").append(deptId).append(" ");

        jpql.append(" ORDER BY fr.createdAt DESC");

        TypedQuery<FundRequest> query = entityManager.createQuery(jpql.toString(), FundRequest.class);
        return query.getResultList();
    }

    @Transactional
    public FundRequest createFundRequest(FundRequest req, Integer userId) {
        req.setRequestNumber(generateRequestNumber());
        req.setSupervisorId(userId);
        req.setStatus("pending");
        if (req.getPriority() == null) req.setPriority("normal");

        FundRequest saved = fundRequestRepo.save(req);

        addAuditTrail(saved.getFundRequestId(), "created", null, "pending", userId, "Fund request created");
        addHistory(saved.getFundRequestId(), "created", "status", null, "pending", userId, "Fund request created");

        return saved;
    }

    @Transactional
    public FundRequest updateFundRequest(Integer id, FundRequest updates, Integer userId, String role) {
        FundRequest fr = fundRequestRepo.findById(id).orElseThrow(() -> new RuntimeException("Not found"));

        if (role.equals("supervisor") && (!fr.getSupervisorId().equals(userId) || !fr.getStatus().equals("pending"))) {
            throw new RuntimeException("Can only update your own pending fund requests");
        }

        if (updates.getTitle() != null && !updates.getTitle().equals(fr.getTitle())) {
            addHistory(id, "updated", "title", fr.getTitle(), updates.getTitle(), userId, "title updated");
            fr.setTitle(updates.getTitle());
        }
        if (updates.getAmount() != null && fr.getAmount().compareTo(updates.getAmount()) != 0) {
            addHistory(id, "updated", "amount", fr.getAmount().toString(), updates.getAmount().toString(), userId, "amount updated");
            fr.setAmount(updates.getAmount());
        }
        // ... (Repeat for description, category, priority) ...

        return fundRequestRepo.save(fr);
    }

    @Transactional
    public FundRequest submitFundRequest(Integer id, Integer userId) {
        FundRequest fr = fundRequestRepo.findById(id).orElseThrow();
        if (!fr.getSupervisorId().equals(userId) || !fr.getStatus().equals("pending")) {
            throw new RuntimeException("Access denied or not pending");
        }

        String oldStatus = fr.getStatus();
        fr.setStatus("submitted");
        FundRequest saved = fundRequestRepo.save(fr);

        addAuditTrail(id, "submitted", oldStatus, "submitted", userId, "Submitted for review");
        addHistory(id, "submitted", "status", oldStatus, "submitted", userId, "Submitted for review");

        return saved;
    }

    @Transactional
    public FundRequest approveFundRequest(Integer id, Integer userId, String notes) {
        FundRequest fr = fundRequestRepo.findById(id).orElseThrow();
        if (!fr.getStatus().equals("submitted")) throw new RuntimeException("Can only approve submitted requests");

        int fiscalYear = Year.now().getValue();
        Budget budget = budgetRepo.findByDepartmentIdAndFiscalYear(fr.getDepartmentId(), fiscalYear)
                .orElseThrow(() -> new RuntimeException("No budget allocated for this department"));

        BigDecimal available = budget.getAllocatedAmount().subtract(budget.getSpentAmount());
        if (available.compareTo(fr.getAmount()) < 0) {
            throw new RuntimeException("Insufficient funds. Available: R" + available);
        }

        // Deduct from budget
        budget.setSpentAmount(budget.getSpentAmount().add(fr.getAmount()));
        budget.setLastUpdated(LocalDateTime.now());
        budgetRepo.save(budget);

        String oldStatus = fr.getStatus();
        fr.setStatus("approved");
        fr.setReviewedBy(userId);
        fr.setReviewedAt(LocalDateTime.now());
        FundRequest saved = fundRequestRepo.save(fr);

        String note = notes != null ? notes : "Fund request approved";
        addAuditTrail(id, "approved", oldStatus, "approved", userId, note);
        addHistory(id, "approved", "status", oldStatus, "approved", userId, note);

        return saved;
    }

    @Transactional
    public FundRequestDocument uploadDocument(Integer frId, MultipartFile file, String docType, Integer userId) throws IOException {
        FundRequest fr = fundRequestRepo.findById(frId).orElseThrow();
        if (!fr.getStatus().equals("pending")) throw new RuntimeException("Can only add documents to pending requests");

        File directory = new File(UPLOAD_DIR);
        if (!directory.exists()) directory.mkdirs();

        String uniqueName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
        Path filePath = Paths.get(UPLOAD_DIR + uniqueName);
        Files.write(filePath, file.getBytes());

        FundRequestDocument doc = new FundRequestDocument();
        doc.setFundRequestId(frId);
        doc.setFileName(uniqueName);
        doc.setFilePath(filePath.toString());
        doc.setFileType(file.getContentType());
        doc.setFileSize((int) file.getSize());
        doc.setDocumentType(docType != null ? docType : "supporting_document");
        doc.setUploadedBy(userId);

        FundRequestDocument savedDoc = documentRepo.save(doc);

        addHistory(frId, "document_added", "documents", null, uniqueName, userId, "Document uploaded");
        return savedDoc;
    }
}