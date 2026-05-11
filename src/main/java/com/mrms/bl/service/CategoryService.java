package com.mrms.bl.service;

import com.mrms.bl.entity.Category;
import com.mrms.bl.repository.CategoryRepository; // You will need to create this standard JpaRepository
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;

@Service
public class CategoryService {
    @Autowired private CategoryRepository categoryRepo;
    @PersistenceContext private EntityManager entityManager;

    public List<Map> getAllCategories(Integer departmentId) {
        StringBuilder sql = new StringBuilder(
                "SELECT new map(c.categoryId as categoryId, c.name as name, c.description as description, " +
                        "c.departmentId as departmentId, d.name as department_name) " +
                        "FROM Category c LEFT JOIN Department d ON c.departmentId = d.departmentId WHERE 1=1 "
        );
        if (departmentId != null) sql.append("AND c.departmentId = ").append(departmentId).append(" ");
        sql.append("ORDER BY c.name");

        return entityManager.createQuery(sql.toString(), Map.class).getResultList();
    }

    public Map getCategoryById(Integer id) {
        String sql = "SELECT new map(c.categoryId as categoryId, c.name as name, c.description as description, " +
                "c.departmentId as departmentId, d.name as department_name) " +
                "FROM Category c LEFT JOIN Department d ON c.departmentId = d.departmentId WHERE c.categoryId = :id";
        List<Map> results = entityManager.createQuery(sql, Map.class).setParameter("id", id).getResultList();
        if (results.isEmpty()) throw new RuntimeException("Category not found");
        return results.get(0);
    }

    public Category create(Category category) { return categoryRepo.save(category); }

    public Category update(Integer id, Category updates) {
        Category cat = categoryRepo.findById(id).orElseThrow(() -> new RuntimeException("Not found"));
        cat.setName(updates.getName());
        cat.setDescription(updates.getDescription());
        cat.setDepartmentId(updates.getDepartmentId());
        return categoryRepo.save(cat);
    }

    public void delete(Integer id) { categoryRepo.deleteById(id); }
}