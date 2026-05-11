package com.mrms.bl.repository;

import com.mrms.bl.entity.Complaint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ComplaintRepository extends JpaRepository<Complaint, Integer> {
    long countByStatus(String status);
    List<Complaint> findTop5ByOrderBySubmissionDateDesc();

    // Query for Report: Group complaints by status
    @Query("SELECT c.status, COUNT(c) FROM Complaint c GROUP BY c.status")
    List<Object[]> countByStatusGrouped();

    // Query for Report: Group complaints by category name
    @Query("SELECT c.category.name, COUNT(c) FROM Complaint c GROUP BY c.category.name")
    List<Object[]> countByCategoryGrouped();

    // Queries for the Resident Dashboard
    long countByResidentId(Integer residentId);
    long countByResidentIdAndStatus(Integer residentId, String status);
    List<Complaint> findTop5ByResidentIdOrderBySubmissionDateDesc(Integer residentId);
    // Fetch ALL complaints for a specific resident, newest first
    List<Complaint> findByResidentIdOrderBySubmissionDateDesc(Integer residentId);
    // Fetch complaints by resident AND status, newest first
    List<Complaint> findByResidentIdAndStatusOrderBySubmissionDateDesc(Integer residentId, String status);
    // Queries for Supervisor
    List<Complaint> findAllByOrderBySubmissionDateDesc();
    List<Complaint> findByProviderIdIsNullOrderBySubmissionDateDesc();
    List<Complaint> findByStatusOrderBySubmissionDateDesc(String status);

    // Queries for Provider Dashboard
    long countByProviderId(Integer providerId);
    long countByProviderIdAndStatus(Integer providerId, String status);
    List<Complaint> findTop5ByProviderIdOrderBySubmissionDateDesc(Integer providerId);

    // Fetch complaints assigned to a provider
    List<Complaint> findByProviderIdOrderBySubmissionDateDesc(Integer providerId);
    List<Complaint> findByProviderIdAndStatusOrderBySubmissionDateDesc(Integer providerId, String status);
}