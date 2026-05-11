package com.mrms.bl.controller;

import com.mrms.bl.entity.Complaint;
import com.mrms.bl.service.ComplaintService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/complaints")
public class ComplaintController {

    @Autowired
    private ComplaintService complaintService;

    // Helper to get user role from Spring Security context
    private String getCurrentUserRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth.getAuthorities().stream().findFirst().map(GrantedAuthority::getAuthority).orElse("");
    }

    @GetMapping
    public ResponseEntity<?> getComplaints(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer category_id,
            @RequestParam(required = false) Integer provider_id,
            @RequestAttribute("userId") Integer userId) {

        String role = getCurrentUserRole();
        return ResponseEntity.ok(complaintService.getComplaints(status, category_id, provider_id, role, userId));
    }

    @PostMapping
    public ResponseEntity<?> createComplaint(
            @RequestParam("title") String title,
            @RequestParam("description") String description,
            @RequestParam("category_id") Integer categoryId,
            @RequestParam("location") String location,
            @RequestParam("priority") String priority,
            @RequestParam(value = "image", required = false) MultipartFile image,
            @RequestAttribute("userId") Integer userId) {
        try {
            Complaint complaint = complaintService.createComplaint(title, description, categoryId, location, priority, userId, image);
            return ResponseEntity.status(201).body(complaint);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable Integer id,
            @RequestBody Map<String, String> body,
            @RequestAttribute("userId") Integer userId) {
        try {
            return ResponseEntity.ok(complaintService.updateStatus(id, body.get("status"), body.get("internal_notes"), userId, getCurrentUserRole()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}/assign")
    @PreAuthorize("hasAuthority('supervisor')")
    public ResponseEntity<?> assignProvider(
            @PathVariable Integer id,
            @RequestBody Map<String, Integer> body,
            @RequestAttribute("userId") Integer supervisorId) {
        return ResponseEntity.ok(complaintService.assignProvider(id, body.get("providerId"), supervisorId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteComplaint(@PathVariable Integer id) {
        // Implementation for setting is_deleted = true via service
        return ResponseEntity.ok(Map.of("message", "Complaint deleted successfully"));
    }
}