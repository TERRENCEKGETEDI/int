package com.mrms.bl.repository;

import com.mrms.bl.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Integer> {

    // This allows you to filter categories by department as seen in your Node.js code
    List<Category> findByDepartmentId(Integer departmentId);

    // This allows you to get categories sorted by name
    List<Category> findAllByOrderByNameAsc();
}