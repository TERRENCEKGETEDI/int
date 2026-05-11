package com.mrms.bl.service;

import com.mrms.bl.entity.Notification;
import com.mrms.bl.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    @Autowired
    private NotificationRepository notificationRepo;

    public List<Notification> getUserNotifications(Integer userId, boolean unreadOnly) {
        if (unreadOnly) {
            return notificationRepo.findByUserIdAndIsSeenFalseOrderByCreatedAtDesc(userId);
        }
        return notificationRepo.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public Notification markAsRead(Integer notificationId, Integer userId) {
        Notification notif = notificationRepo.findByNotificationIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new RuntimeException("Notification not found or access denied"));
        notif.setIsSeen(true);
        return notificationRepo.save(notif);
    }

    @Transactional
    public void markAllAsRead(Integer userId) {
        notificationRepo.markAllAsReadForUser(userId);
    }

    @Transactional
    public void deleteNotification(Integer notificationId, Integer userId) {
        Notification notif = notificationRepo.findByNotificationIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new RuntimeException("Notification not found or access denied"));
        notificationRepo.delete(notif);
    }
}