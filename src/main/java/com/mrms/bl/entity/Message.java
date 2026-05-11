package com.mrms.bl.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "message")
@Data
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "message_id") // Node schema used message_id, but your Node code queried 'id'. We will map to message_id per your schema.
    private Integer messageId;

    @Column(name = "sender_id")
    private Integer senderId;

    @Column(name = "receiver_id")
    private Integer receiverId;

    @Column(name = "complaint_id")
    private Integer complaintId;

    @Column(name = "residence_id")
    private Integer residenceId;

    // We add a transient conversation_id to map to your Node.js code,
    // even though it wasn't in the original SQL schema you provided.
    @Column(name = "conversation_id")
    private Integer conversationId;

    private String subject; // Note: Subject wasn't in the original schema but is heavily used in the Node code.

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    @Column(name = "is_read")
    private Boolean isRead = false;

    @Column(name = "is_system_message")
    private Boolean isSystemMessage = false;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;
}