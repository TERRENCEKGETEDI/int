package com.mrms.bl.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "fund_request")
@Data
public class FundRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "fund_request_id")
    private Integer fundRequestId;

    @Column(name = "request_number", unique = true, length = 50)
    private String requestNumber;

    @Column(name = "supervisor_id", nullable = false)
    private Integer supervisorId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "department_id")
    private Integer departmentId;

    @Column(name = "category_id")
    private Integer categoryId;

    @Column(length = 50)
    private String status = "pending";

    @Column(length = 20)
    private String priority = "normal";

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "reviewed_by")
    private Integer reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;
}