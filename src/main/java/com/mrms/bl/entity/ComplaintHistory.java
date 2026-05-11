package com.mrms.bl.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "complaint_history")
@Data
public class ComplaintHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "history_id")
    private Integer historyId;

    @Column(name = "complaint_id")
    private Integer complaintId;

    private String status;

    @Column(name = "updated_by")
    private Integer updatedBy;

    @Column(name = "update_note")
    private String updateNote;

    @Column(name = "update_date")
    private LocalDateTime updateDate;
}