package com.mrms.bl.repository;

import com.mrms.bl.entity.FundRequestDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FundRequestDocumentRepository extends JpaRepository<FundRequestDocument, Integer> {
}