package com.mrms.bl.repository;

import com.mrms.bl.entity.Budget;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Integer> {
    Optional<Budget> findByDepartmentIdAndFiscalYear(Integer departmentId, Integer fiscalYear);


}