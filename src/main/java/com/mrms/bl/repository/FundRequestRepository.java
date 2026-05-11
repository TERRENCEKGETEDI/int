package com.mrms.bl.repository;

import com.mrms.bl.entity.FundRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Map;

public interface FundRequestRepository extends JpaRepository<FundRequest, Integer> {

    // Custom query for your summary stats
    @Query(value = "SELECT " +
            "COUNT(*) as total_requests, " +
            "COUNT(CASE WHEN status = 'pending' THEN 1 END) as pending, " +
            "COUNT(CASE WHEN status = 'submitted' THEN 1 END) as submitted, " +
            "COUNT(CASE WHEN status = 'approved' THEN 1 END) as approved, " +
            "COUNT(CASE WHEN status = 'rejected' THEN 1 END) as rejected, " +
            "COALESCE(SUM(CASE WHEN status = 'approved' THEN amount ELSE 0 END), 0) as total_approved_amount, " +
            "COALESCE(SUM(amount), 0) as total_requested_amount " +
            "FROM fund_request", nativeQuery = true)
    Map<String, Object> getFundRequestSummaryStats();

    // Custom query for your department stats
    @Query(value = "SELECT d.name, COUNT(fr.fund_request_id) as request_count, COALESCE(SUM(fr.amount), 0) as total_amount " +
            "FROM department d LEFT JOIN fund_request fr ON d.department_id = fr.department_id " +
            "GROUP BY d.department_id, d.name ORDER BY total_amount DESC", nativeQuery = true)
    List<Map<String, Object>> getDepartmentStats();
    List<FundRequest> findBySupervisorIdOrderByCreatedAtDesc(Integer supervisorId);

    // Queries for Finance Review
    List<FundRequest> findAllByOrderByCreatedAtDesc();
    List<FundRequest> findByStatusOrderByCreatedAtDesc(String status);

    long countByStatus(String status);

    @org.springframework.data.jpa.repository.Query("SELECT COALESCE(SUM(f.amount), 0) FROM FundRequest f WHERE f.status = 'approved'")
    java.math.BigDecimal getTotalApprovedAmount();
}