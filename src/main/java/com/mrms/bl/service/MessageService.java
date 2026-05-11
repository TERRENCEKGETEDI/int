package com.mrms.bl.service;

import com.mrms.bl.entity.Message;
import com.mrms.bl.entity.User;
import com.mrms.bl.repository.MessageRepository;
import com.mrms.bl.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class MessageService {

    @Autowired
    private MessageRepository messageRepo;

    @Autowired
    private UserRepository userRepo;

    @PersistenceContext
    private EntityManager entityManager;

    public List<Message> getMessages(Integer userId, String role, Integer conversationId, String folder) {
        StringBuilder jpql = new StringBuilder("SELECT m FROM Message m WHERE 1=1 ");

        if (!"admin".equals(role)) {
            jpql.append(" AND (m.senderId = :userId OR m.receiverId = :userId) ");
        }

        if (conversationId != null) {
            jpql.append(" AND m.conversationId = :conversationId ");
        }

        if ("sent".equals(folder)) {
            jpql.append(" AND m.senderId = :userId ");
        } else if ("inbox".equals(folder) && !"admin".equals(role)) {
            jpql.append(" AND m.receiverId = :userId ");
        }

        jpql.append(" ORDER BY m.createdAt DESC");

        TypedQuery<Message> query = entityManager.createQuery(jpql.toString(), Message.class);

        if (jpql.toString().contains(":userId")) query.setParameter("userId", userId);
        if (conversationId != null) query.setParameter("conversationId", conversationId);

        return query.getResultList();
    }

    public List<Message> getAllMessagesForAdmin(String fromDate, String toDate, Integer senderId, Integer receiverId) {
        StringBuilder jpql = new StringBuilder("SELECT m FROM Message m WHERE 1=1 ");

        if (fromDate != null) jpql.append(" AND m.createdAt >= :fromDate ");
        if (toDate != null) jpql.append(" AND m.createdAt <= :toDate ");
        if (senderId != null) jpql.append(" AND m.senderId = :senderId ");
        if (receiverId != null) jpql.append(" AND m.receiverId = :receiverId ");

        jpql.append(" ORDER BY m.createdAt DESC");

        TypedQuery<Message> query = entityManager.createQuery(jpql.toString(), Message.class);

        if (fromDate != null) query.setParameter("fromDate", LocalDateTime.parse(fromDate));
        if (toDate != null) query.setParameter("toDate", LocalDateTime.parse(toDate));
        if (senderId != null) query.setParameter("senderId", senderId);
        if (receiverId != null) query.setParameter("receiverId", receiverId);

        return query.getResultList();
    }

    @Transactional
    public Message sendMessage(Integer senderId, Integer receiverId, String subject, String content, Integer residenceId, boolean isSystem) {
        Message msg = new Message();
        msg.setSenderId(senderId);
        msg.setReceiverId(receiverId);
        msg.setResidenceId(residenceId);
        msg.setSubject(subject);
        msg.setContent(content);
        msg.setIsSystemMessage(isSystem);
        msg.setIsRead(false);
        return messageRepo.save(msg);
    }

    @Transactional
    public int broadcastMessage(Integer senderId, String subject, String content, List<String> targetRoles) {
        List<User> targetUsers;
        if (targetRoles != null && !targetRoles.isEmpty()) {
            targetUsers = userRepo.findByRoleIn(targetRoles);
        } else {
            targetUsers = userRepo.findAll();
        }

        for (User u : targetUsers) {
            sendMessage(senderId, u.getUserId(), subject, content, null, true);
        }
        return targetUsers.size();
    }

    @Transactional
    public Message markAsRead(Integer msgId, Integer userId, String role) {
        Message msg = messageRepo.findById(msgId).orElseThrow(() -> new RuntimeException("Message not found"));
        if (!"admin".equals(role) && !userId.equals(msg.getReceiverId())) {
            throw new RuntimeException("Access denied");
        }
        msg.setIsRead(true);
        msg.setReadAt(LocalDateTime.now());
        return messageRepo.save(msg);
    }

    @Transactional
    public void deleteMessage(Integer msgId, Integer userId, String role) {
        Message msg = messageRepo.findById(msgId).orElseThrow(() -> new RuntimeException("Message not found"));
        if (!"admin".equals(role) && !userId.equals(msg.getSenderId()) && !userId.equals(msg.getReceiverId())) {
            throw new RuntimeException("Access denied");
        }
        messageRepo.delete(msg);
    }

    public long getUnreadCount(Integer userId, String role) {
        if ("admin".equals(role)) {
            return messageRepo.countAllUnread();
        }
        return messageRepo.countUnreadForUser(userId);
    }
}