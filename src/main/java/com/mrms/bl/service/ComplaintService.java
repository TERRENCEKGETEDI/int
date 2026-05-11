package com.mrms.bl.service;

import com.mrms.bl.entity.Complaint;
import com.mrms.bl.entity.ComplaintHistory;
import com.mrms.bl.entity.ComplaintImage;
import com.mrms.bl.entity.User;
import com.mrms.bl.repository.ComplaintRepository;
import com.mrms.bl.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ComplaintService {

    @Autowired
    private ComplaintRepository complaintRepository;

    @Autowired
    private UserRepository userRepository;

    @PersistenceContext
    private EntityManager entityManager;

    private final String UPLOAD_DIR = "uploads/complaints/";

    // Mimics the complex dynamic SQL query in GET /complaints
    public List<Complaint> getComplaints(String status, Integer categoryId, Integer providerId, String userRole, Integer userId) {
        StringBuilder jpql = new StringBuilder("SELECT c FROM Complaint c WHERE c.isDeleted = false");

        // Use parameters (:userId) instead of direct concatenation
        if (userRole.equals("resident")) {
            jpql.append(" AND c.residentId = :userId");
        } else if (userRole.equals("provider") || userRole.equals("service_provider")) {
            jpql.append(" AND c.providerId = :userId");
        }

        if (status != null) jpql.append(" AND c.status = :status");
        if (categoryId != null) jpql.append(" AND c.categoryId = :categoryId");

        TypedQuery<Complaint> query = entityManager.createQuery(jpql.toString(), Complaint.class);

        // Set parameters safely
        if (jpql.toString().contains(":userId")) query.setParameter("userId", userId);
        if (status != null) query.setParameter("status", status);
        if (categoryId != null) query.setParameter("categoryId", categoryId);

        return query.getResultList();
    }

    public Complaint createComplaint(String title, String description, Integer categoryId, String location, String priority, Integer residentId, MultipartFile file) throws IOException {
        Complaint complaint = new Complaint();
        complaint.setTitle(title);
        // Note: You'll need to fetch the User entity for resident and Category entity for category to set them here
        complaint.setDescription(description);
        complaint.setLocation(location);
        complaint.setPriority(priority);
        complaint.setStatus("pending");

        Complaint savedComplaint = complaintRepository.save(complaint);

        // Multer replacement logic
        if (file != null && !file.isEmpty()) {
            File directory = new File(UPLOAD_DIR);
            if (!directory.exists()) directory.mkdirs();

            String filename = "complaint_" + residentId + "_" + System.currentTimeMillis() + "_" + file.getOriginalFilename();
            Path filePath = Paths.get(UPLOAD_DIR + filename);
            Files.write(filePath, file.getBytes());

            ComplaintImage image = new ComplaintImage();
            image.setComplaintId(savedComplaint.getComplaintId());
            image.setImagePath("complaints/" + filename);
            // Save image via ComplaintImageRepository (needs to be created)
        }

        return savedComplaint;
    }

    public Complaint updateStatus(Integer complaintId, String status, String internalNotes, Integer userId, String userRole) {
        Complaint complaint = complaintRepository.findById(complaintId).orElseThrow(() -> new RuntimeException("Not found"));

        if (userRole.equals("provider") || userRole.equals("service_provider")) {
            if (!complaint.getProviderId().equals(userId)) {
                throw new RuntimeException("You are not assigned to this complaint");
            }
        }

        complaint.setStatus(status);
        if (internalNotes != null) complaint.setInternalNotes(internalNotes);
        complaint.setInternalStatus(status);
        Complaint updated = complaintRepository.save(complaint);

        // Log History
        ComplaintHistory history = new ComplaintHistory();
        history.setComplaintId(complaintId);
        history.setStatus("Status changed to " + status);
        history.setUpdatedBy(userId);
        history.setUpdateNote(internalNotes != null ? internalNotes : "");
        history.setUpdateDate(LocalDateTime.now());
        // Save history via ComplaintHistoryRepository

        return updated;
    }

    public Complaint assignProvider(Integer complaintId, Integer providerId, Integer supervisorId) {
        Complaint complaint = complaintRepository.findById(complaintId).orElseThrow();
        complaint.setProviderId(providerId);
        complaint.setStatus("in-progress");
        complaint.setInternalStatus("in-progress");
        return complaintRepository.save(complaint);
    }
}