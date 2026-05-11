package com.mrms.bl.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payment")
@Data
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payment_id")
    private Integer paymentId;

    @Column(name = "complaint_id")
    private Integer complaintId;

    @Column(name = "payer_id")
    private Integer payerId;

    @Column(name = "provider_id")
    private Integer providerId;

    private BigDecimal amount;

    @Column(name = "payment_type")
    private String paymentType;

    private String status;
    private String description;

    @Column(name = "payment_date")
    private LocalDateTime paymentDate;
}