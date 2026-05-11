package com.mrms.bl.repository;

import com.mrms.bl.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Integer> {

    // Query for Report: Group payments by status, count them, and sum the amounts
    @Query("SELECT p.status, COUNT(p), SUM(p.amount) FROM Payment p GROUP BY p.status")
    List<Object[]> getPaymentStatsGrouped();
    // Queries for Finance Dashboard
    long countByStatus(String status);
    List<Payment> findTop5ByOrderByPaymentDateDesc();

    // Custom query to sum up all payment amounts safely
    @org.springframework.data.jpa.repository.Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p")
    java.math.BigDecimal getTotalPaymentAmount();

    // Queries for Manage Payments Page
    List<Payment> findAllByOrderByPaymentDateDesc();
    List<Payment> findByStatusOrderByPaymentDateDesc(String status);
}