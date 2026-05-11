package com.mrms.bl.repository;

import com.mrms.bl.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {

    // Fixes the findByEmail error
    Optional<User> findByEmail(String email);

    // Fixes the findByRoleIn error (used for broadcasting messages)
    List<User> findByRoleIn(List<String> roles);

    // Fixes the findByRole error (used for filtering users)
    List<User> findByRole(String role);


    // Query for Report: Group users by role
    @Query("SELECT u.role, COUNT(u) FROM User u GROUP BY u.role")
    List<Object[]> countByRoleGrouped();
}