package com.mrms.bl.controller;

import com.mrms.bl.entity.Message;
import com.mrms.bl.service.MessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/messages")
public class MessageController {

    @Autowired
    private MessageService messageService;

    /**
     * Helper to retrieve the current user's role from the SecurityContext
     */
    private String getCurrentUserRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth.getAuthorities().stream()
                .findFirst()
                .map(GrantedAuthority::getAuthority)
                .orElse("");
    }

    // Get all messages for the current user (Inbox/Sent)
    @GetMapping
    public ResponseEntity<?> getMessages(
            @RequestParam(required = false) Integer conversation_id,
            @RequestParam(required = false) String folder,
            @RequestAttribute("userId") Integer userId) {
        List<Message> messages = messageService.getMessages(userId, getCurrentUserRole(), conversation_id, folder);
        return ResponseEntity.ok(messages);
    }

    // Admin only - Full visibility of all system messages
    @GetMapping("/all")
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> getAllMessagesAdmin(
            @RequestParam(required = false) String from_date,
            @RequestParam(required = false) String to_date,
            @RequestParam(required = false) Integer sender_id,
            @RequestParam(required = false) Integer receiver_id) {
        List<Message> messages = messageService.getAllMessagesForAdmin(from_date, to_date, sender_id, receiver_id);
        return ResponseEntity.ok(messages);
    }

    // Send a message to a specific user
    @PostMapping
    public ResponseEntity<?> sendMessage(@RequestBody Map<String, Object> body, @RequestAttribute("userId") Integer userId) {
        if (body.get("residence_id") != null) {
            return ResponseEntity.status(403).body(Map.of("error", "Cannot send messages to residences directly. Use the residence messaging endpoint."));
        }
        try {
            Message msg = messageService.sendMessage(
                    userId,
                    (Integer) body.get("receiver_id"),
                    (String) body.get("subject"),
                    (String) body.get("content"),
                    null,
                    false
            );
            return ResponseEntity.status(201).body(msg);
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }

    // Send a message to an entire residence (Admin only)
    @PostMapping("/residence")
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> sendToResidence(@RequestBody Map<String, Object> body, @RequestAttribute("userId") Integer userId) {
        Integer resId = (Integer) body.get("residence_id");
        if (resId == null) return ResponseEntity.badRequest().body(Map.of("error", "Residence ID is required"));

        Message msg = messageService.sendMessage(
                userId,
                null,
                (String) body.get("subject"),
                (String) body.get("content"),
                resId,
                true
        );
        return ResponseEntity.status(201).body(msg);
    }

    // Broadcast message to all users or specific roles (Admin only)
    @PostMapping("/broadcast")
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> broadcastMessage(@RequestBody Map<String, Object> body, @RequestAttribute("userId") Integer userId) {
        @SuppressWarnings("unchecked")
        List<String> targetRoles = (List<String>) body.get("target_roles");
        int count = messageService.broadcastMessage(userId, (String) body.get("subject"), (String) body.get("content"), targetRoles);
        return ResponseEntity.status(201).body(Map.of("message", "Broadcast sent to " + count + " users"));
    }

    // Mark a message as read
    @PutMapping("/{id}/read")
    public ResponseEntity<?> markMessageRead(@PathVariable Integer id, @RequestAttribute("userId") Integer userId) {
        try {
            Message msg = messageService.markAsRead(id, userId, getCurrentUserRole());
            return ResponseEntity.ok(msg);
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }

    // Delete a message
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteMessage(@PathVariable Integer id, @RequestAttribute("userId") Integer userId) {
        try {
            messageService.deleteMessage(id, userId, getCurrentUserRole());
            return ResponseEntity.ok(Map.of("message", "Message deleted"));
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }

    // Get unread message count for the notification badge
    @GetMapping("/unread/count")
    public ResponseEntity<?> getUnreadCount(@RequestAttribute("userId") Integer userId) {
        long count = messageService.getUnreadCount(userId, getCurrentUserRole());
        return ResponseEntity.ok(Map.of("count", count));
    }
}