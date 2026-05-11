package com.mrms.bl.repository;

import com.mrms.bl.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Integer> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(Integer userId);

    List<Notification> findByUserIdAndIsSeenFalseOrderByCreatedAtDesc(Integer userId);

    Optional<Notification> findByNotificationIdAndUserId(Integer notificationId, Integer userId);

    @Modifying
    @Query("UPDATE Notification n SET n.isSeen = true WHERE n.userId = :userId AND n.isSeen = false")
    void markAllAsReadForUser(Integer userId);
}