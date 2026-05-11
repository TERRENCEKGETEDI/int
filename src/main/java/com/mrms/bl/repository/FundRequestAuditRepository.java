package com.mrms.bl.repository;

import com.mrms.bl.entity.FundRequestAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FundRequestAuditRepository extends JpaRepository<FundRequestAudit, Integer> {

    // Allows you to fetch the full audit trail for a specific request
    List<FundRequestAudit> findByFundRequestIdOrderByCreatedAtDesc(Integer fundRequestId);
}