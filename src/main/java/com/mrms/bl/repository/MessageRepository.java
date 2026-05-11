package com.mrms.bl.repository;

import com.mrms.bl.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface MessageRepository extends JpaRepository<Message, Integer> {

    @Query("SELECT COUNT(m) FROM Message m WHERE m.isRead = false")
    long countAllUnread();

    @Query("SELECT COUNT(m) FROM Message m WHERE m.isRead = false AND m.receiverId = :userId")
    long countUnreadForUser(@Param("userId") Integer userId);
}