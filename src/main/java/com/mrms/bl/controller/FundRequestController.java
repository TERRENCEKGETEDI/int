package com.mrms.bl.controller;

import com.mrms.bl.entity.FundRequest;
import com.mrms.bl.repository.FundRequestRepository;
import com.mrms.bl.service.FundRequestService;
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
@RequestMapping("/fund-requests")
public class FundRequestController {

    @Autowired private FundRequestService frService;
    @Autowired private FundRequestRepository frRepo; // For direct stat queries

    private String getCurrentUserRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth.getAuthorities().stream().findFirst().map(GrantedAuthority::getAuthority).orElse("");
    }

    @GetMapping
    public ResponseEntity<?> getAllRequests(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer department_id) {
        return ResponseEntity.ok(frService.getFundRequests(getCurrentUserRole(), status, department_id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('supervisor')")
    public ResponseEntity<?> createRequest(@RequestBody FundRequest request, @RequestAttribute("userId") Integer userId) {
        try {
            return ResponseEntity.status(201).body(frService.createFundRequest(request, userId));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateRequest(
            @PathVariable Integer id,
            @RequestBody FundRequest request,
            @RequestAttribute("userId") Integer userId) {
        try {
            return ResponseEntity.ok(frService.updateFundRequest(id, request, userId, getCurrentUserRole()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('supervisor')")
    public ResponseEntity<?> submitRequest(@PathVariable Integer id, @RequestAttribute("userId") Integer userId) {
        try {
            return ResponseEntity.ok(frService.submitFundRequest(id, userId));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('finance')")
    public ResponseEntity<?> approveRequest(
            @PathVariable Integer id,
            @RequestBody(required = false) Map<String, String> body,
            @RequestAttribute("userId") Integer userId) {
        try {
            String notes = body != null ? body.get("notes") : null;
            return ResponseEntity.ok(frService.approveFundRequest(id, userId, notes));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/documents")
    public ResponseEntity<?> uploadDocument(
            @PathVariable Integer id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "document_type", required = false) String docType,
            @RequestAttribute("userId") Integer userId) {
        try {
            return ResponseEntity.status(201).body(frService.uploadDocument(id, file, docType, userId));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/stats/summary")
    @PreAuthorize("hasAnyAuthority('admin', 'finance', 'supervisor')")
    public ResponseEntity<?> getStats() {
        Map<String, Object> summary = frRepo.getFundRequestSummaryStats();
        Object byDepartment = frRepo.getDepartmentStats();
        return ResponseEntity.ok(Map.of("summary", summary, "by_department", byDepartment));
    }
}