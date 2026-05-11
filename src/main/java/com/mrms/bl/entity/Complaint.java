package com.mrms.bl.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "complaint")
@Data
public class Complaint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "complaint_id")
    private Integer complaintId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "resident_id", nullable = false)
    private Integer residentId;

    @Column(name = "category_id")
    private Integer categoryId;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 255)
    private String location;

    @Column(length = 50)
    private String status = "pending";

    @Column(length = 50)
    private String priority;

    @Column(name = "provider_id")
    private Integer providerId;

    // --- MISSING FIELDS FIXED BELOW ---

    @Column(name = "internal_notes", columnDefinition = "TEXT")
    private String internalNotes;

    @Column(name = "internal_status", length = 50)
    private String internalStatus;

    // ----------------------------------

    @Column(name = "due_date")
    private LocalDateTime dueDate;

    @Column(name = "fault_type")
    private String faultType;

    @Column(name = "estimated_cost")
    private BigDecimal estimatedCost;

    @Column(name = "final_cost")
    private BigDecimal finalCost;

    @Column(name = "submission_date", insertable = false, updatable = false)
    private LocalDateTime submissionDate;

    @Column(name = "is_deleted")
    private Boolean isDeleted = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", insertable = false, updatable = false)
    private Category category;
}