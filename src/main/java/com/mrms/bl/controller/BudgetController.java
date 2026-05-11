package com.mrms.bl.controller;

import com.mrms.bl.entity.Budget;
import com.mrms.bl.service.BudgetService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/budgets")
public class BudgetController {

    @Autowired private BudgetService budgetService;

    @GetMapping
    public ResponseEntity<?> getAll(@RequestParam(required = false) Integer department_id, @RequestParam(required = false) Integer fiscal_year) {
        return ResponseEntity.ok(budgetService.getBudgets(department_id, fiscal_year));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('finance')")
    public ResponseEntity<?> create(@RequestBody Budget budget) {
        try { return ResponseEntity.status(201).body(budgetService.create(budget)); }
        catch (RuntimeException e) { return ResponseEntity.status(400).body(Map.of("error", e.getMessage())); }
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('finance')")
    public ResponseEntity<?> update(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        try {
            BigDecimal amount = new BigDecimal(body.get("allocated_amount").toString());
            return ResponseEntity.ok(budgetService.updateAmount(id, amount));
        } catch (RuntimeException e) {
            return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('finance')")
    public ResponseEntity<?> delete(@PathVariable Integer id) {
        budgetService.delete(id);
        return ResponseEntity.ok(Map.of("message", "Budget deleted successfully"));
    }
}