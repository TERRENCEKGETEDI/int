package com.mrms.bl.controller;

import com.mrms.bl.entity.Department;
import com.mrms.bl.service.DepartmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/departments")
public class DepartmentController {

    @Autowired private DepartmentService departmentService;

    // Public / Authenticated Routes
    @GetMapping
    public ResponseEntity<?> getAll() { return ResponseEntity.ok(departmentService.getAll()); }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        try { return ResponseEntity.ok(departmentService.getById(id)); }
        catch (RuntimeException e) { return ResponseEntity.status(404).body(Map.of("error", e.getMessage())); }
    }

    // Admin Only Routes
    @PostMapping
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> create(@RequestBody Department dept) {
        return ResponseEntity.status(201).body(departmentService.create(dept));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> update(@PathVariable Integer id, @RequestBody Department dept) {
        try { return ResponseEntity.ok(departmentService.update(id, dept)); }
        catch (RuntimeException e) { return ResponseEntity.status(404).body(Map.of("error", e.getMessage())); }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> delete(@PathVariable Integer id) {
        departmentService.delete(id);
        return ResponseEntity.ok(Map.of("message", "Department deleted"));
    }
}