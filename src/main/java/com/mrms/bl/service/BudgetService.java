package com.mrms.bl.service;

import com.mrms.bl.entity.Budget;
import com.mrms.bl.repository.BudgetRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class BudgetService {
    @Autowired private BudgetRepository budgetRepo;
    @PersistenceContext private EntityManager entityManager;

    public List<Map> getBudgets(Integer departmentId, Integer fiscalYear) {
        StringBuilder sql = new StringBuilder(
                "SELECT new map(b.budgetId as budgetId, b.departmentId as departmentId, " +
                        "b.allocatedAmount as allocatedAmount, b.spentAmount as spentAmount, " +
                        "b.fiscalYear as fiscalYear, b.lastUpdated as lastUpdated, d.name as department_name) " +
                        "FROM Budget b LEFT JOIN Department d ON b.departmentId = d.departmentId WHERE 1=1 "
        );
        if (departmentId != null) sql.append("AND b.departmentId = ").append(departmentId).append(" ");
        if (fiscalYear != null) sql.append("AND b.fiscalYear = ").append(fiscalYear).append(" ");
        sql.append("ORDER BY b.fiscalYear DESC, b.departmentId");

        return entityManager.createQuery(sql.toString(), Map.class).getResultList();
    }

    public Budget create(Budget budget) {
        Optional<Budget> existing = budgetRepo.findByDepartmentIdAndFiscalYear(budget.getDepartmentId(), budget.getFiscalYear());
        if (existing.isPresent()) {
            throw new RuntimeException("Budget already exists for this department and year");
        }
        return budgetRepo.save(budget);
    }

    public Budget updateAmount(Integer id, BigDecimal allocatedAmount) {
        Budget budget = budgetRepo.findById(id).orElseThrow(() -> new RuntimeException("Budget not found"));
        budget.setAllocatedAmount(allocatedAmount);
        budget.setLastUpdated(LocalDateTime.now());
        return budgetRepo.save(budget);
    }

    public void delete(Integer id) { budgetRepo.deleteById(id); }
}