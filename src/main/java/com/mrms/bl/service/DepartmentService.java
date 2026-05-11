package com.mrms.bl.service;

import com.mrms.bl.entity.Department;
import com.mrms.bl.repository.DepartmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class DepartmentService {
    @Autowired private DepartmentRepository departmentRepo;

    public List<Department> getAll() { return departmentRepo.findAllByOrderByNameAsc(); }

    public Department getById(Integer id) {
        return departmentRepo.findById(id).orElseThrow(() -> new RuntimeException("Department not found"));
    }

    public Department create(Department dept) { return departmentRepo.save(dept); }

    public Department update(Integer id, Department updates) {
        Department dept = getById(id);
        dept.setName(updates.getName());
        dept.setDescription(updates.getDescription());
        return departmentRepo.save(dept);
    }

    public void delete(Integer id) { departmentRepo.deleteById(id); }
}