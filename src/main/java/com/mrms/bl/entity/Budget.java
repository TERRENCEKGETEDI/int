package com.mrms.bl.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "budget")
@Data
public class Budget {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "budget_id")
    private Integer budgetId;

    @Column(name = "department_id")
    private Integer departmentId;

    @Column(name = "fiscal_year")
    private Integer fiscalYear;

    @Column(name = "allocated_amount")
    private BigDecimal allocatedAmount;

    @Column(name = "spent_amount")
    private BigDecimal spentAmount = BigDecimal.ZERO;

    @Column(name = "last_updated")
    private LocalDateTime lastUpdated;
}