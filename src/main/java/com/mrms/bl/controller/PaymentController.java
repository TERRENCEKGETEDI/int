package com.mrms.bl.controller;

import com.mrms.bl.entity.Payment;
import com.mrms.bl.service.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;

    private String getCurrentUserRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth.getAuthorities().stream().findFirst().map(GrantedAuthority::getAuthority).orElse("");
    }

    @GetMapping
    public ResponseEntity<?> getPayments(
            @RequestParam(required = false) Integer complaint_id,
            @RequestParam(required = false) String status,
            @RequestAttribute("userId") Integer userId) {
        return ResponseEntity.ok(paymentService.getPayments(getCurrentUserRole(), userId, complaint_id, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getPayment(@PathVariable Integer id) {
        try {
            return ResponseEntity.ok(paymentService.getPaymentById(id));
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<?> createPayment(@RequestBody Map<String, Object> body, @RequestAttribute("userId") Integer userId) {
        try {
            Integer complaintId = (Integer) body.get("complaint_id");
            // Handle parsing amount safely depending on how it arrives in JSON
            BigDecimal amount = new BigDecimal(body.get("amount").toString());
            String paymentType = (String) body.get("payment_type");
            String description = (String) body.get("description");
            String proofFile = (String) body.get("proof_file");

            Payment payment = paymentService.createPayment(userId, complaintId, amount, paymentType, description, proofFile);
            return ResponseEntity.status(201).body(payment);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        }
    }

    // Restricting status updates to admins via @PreAuthorize
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> updateStatus(@PathVariable Integer id, @RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(paymentService.updateStatus(id, body.get("status")));
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> approvePayment(@PathVariable Integer id) {
        try {
            return ResponseEntity.ok(paymentService.approvePayment(id));
        } catch (RuntimeException e) {
            // Returns 400 for logic errors (like missing department) and 404 for missing payment
            int statusCode = e.getMessage().contains("found") ? 404 : 400;
            return ResponseEntity.status(statusCode).body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> rejectPayment(@PathVariable Integer id) {
        try {
            return ResponseEntity.ok(paymentService.updateStatus(id, "rejected"));
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }
}