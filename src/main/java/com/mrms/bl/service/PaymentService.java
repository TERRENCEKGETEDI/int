package com.mrms.bl.service;

import com.mrms.bl.entity.*;
import com.mrms.bl.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.Map;

@Service
public class PaymentService {

    @Autowired private PaymentRepository paymentRepo;
    @Autowired private ComplaintRepository complaintRepo;
    @Autowired private ComplaintFileRepository complaintFileRepo;
    @Autowired private BudgetRepository budgetRepo;

    @PersistenceContext
    private EntityManager entityManager;

    @SuppressWarnings("rawtypes")
    public List<Map> getPayments(String role, Integer userId, Integer complaintId, String status) {
        StringBuilder sql = new StringBuilder(
                "SELECT new map(p.paymentId as paymentId, p.amount as amount, p.paymentType as paymentType, " +
                        "p.status as status, p.description as description, c.title as complaint_title) " +
                        "FROM Payment p LEFT JOIN Complaint c ON p.complaintId = c.complaintId WHERE 1=1"
        );

        if ("resident".equals(role)) {
            sql.append(" AND p.payerId = ").append(userId);
        }
        if (complaintId != null) {
            sql.append(" AND p.complaintId = ").append(complaintId);
        }
        if (status != null) {
            sql.append(" AND p.status = '").append(status).append("'");
        }

        return entityManager.createQuery(sql.toString(), Map.class).getResultList();
    }

    // Fixes: cannot find symbol: method getPaymentById(java.lang.Integer)
    public Payment getPaymentById(Integer id) {
        return paymentRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Payment not found"));
    }

    @Transactional
    public Payment createPayment(Integer payerId, Integer complaintId, BigDecimal amount, String type, String desc, String proof) {
        Payment p = new Payment();
        p.setPayerId(payerId);
        p.setComplaintId(complaintId);
        p.setAmount(amount);
        p.setPaymentType(type);
        p.setDescription(desc);
        p.setStatus("pending");

        Payment saved = paymentRepo.save(p);

        if (proof != null) {
            ComplaintFile file = new ComplaintFile();
            file.setComplaintId(complaintId);
            file.setFileName("proof_of_payment.png");
            file.setFilePath(proof);
            file.setFileType("payment_proof");
            file.setUploadDate(LocalDateTime.now());
            complaintFileRepo.save(file);
        }
        return saved;
    }

    // Fixes: cannot find symbol: method updateStatus(java.lang.Integer, java.lang.String)
    @Transactional
    public Payment updateStatus(Integer id, String status) {
        Payment p = getPaymentById(id);
        p.setStatus(status);

        // If the status is being updated to approved, trigger the budget logic
        if ("approved".equals(status)) {
            return approvePayment(id);
        }

        return paymentRepo.save(p);
    }

    @Transactional
    public Payment approvePayment(Integer paymentId) {
        Payment p = paymentRepo.findById(paymentId).orElseThrow(() -> new RuntimeException("Payment not found"));

        // Ensure there is a complaint linked before trying to find category/department
        if (p.getComplaintId() != null) {
            Complaint c = complaintRepo.findById(p.getComplaintId())
                    .orElseThrow(() -> new RuntimeException("Complaint linked to payment not found"));

            if ("donation".equals(p.getPaymentType())) {
                int year = Year.now().getValue();
                Integer deptId = c.getCategoryId();

                Budget b = budgetRepo.findByDepartmentIdAndFiscalYear(deptId, year)
                        .orElseGet(() -> {
                            Budget nb = new Budget();
                            nb.setDepartmentId(deptId);
                            nb.setFiscalYear(year);
                            nb.setAllocatedAmount(BigDecimal.ZERO);
                            return nb;
                        });

                b.setAllocatedAmount(b.getAllocatedAmount().add(p.getAmount()));
                b.setLastUpdated(LocalDateTime.now());
                budgetRepo.save(b);
            }
        }

        p.setStatus("approved");
        return paymentRepo.save(p);
    }
}