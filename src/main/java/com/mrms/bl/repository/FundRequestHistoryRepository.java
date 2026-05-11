package com.mrms.bl.repository;

import com.mrms.bl.entity.FundRequestHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FundRequestHistoryRepository extends JpaRepository<FundRequestHistory, Integer> {
}