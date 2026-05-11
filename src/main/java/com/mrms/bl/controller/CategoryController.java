package com.mrms.bl.controller;

import com.mrms.bl.entity.Category;
import com.mrms.bl.service.CategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/categories")
public class CategoryController {

    @Autowired private CategoryService categoryService;

    @GetMapping
    public ResponseEntity<?> getAll(@RequestParam(required = false) Integer department_id) {
        return ResponseEntity.ok(categoryService.getAllCategories(department_id));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Integer id) {
        try { return ResponseEntity.ok(categoryService.getCategoryById(id)); }
        catch (RuntimeException e) { return ResponseEntity.status(404).body(Map.of("error", e.getMessage())); }
    }

    @PostMapping
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> create(@RequestBody Category cat) {
        return ResponseEntity.status(201).body(categoryService.create(cat));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> update(@PathVariable Integer id, @RequestBody Category cat) {
        try { return ResponseEntity.ok(categoryService.update(id, cat)); }
        catch (RuntimeException e) { return ResponseEntity.status(404).body(Map.of("error", e.getMessage())); }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('admin')")
    public ResponseEntity<?> delete(@PathVariable Integer id) {
        categoryService.delete(id);
        return ResponseEntity.ok(Map.of("message", "Category deleted"));
    }
}