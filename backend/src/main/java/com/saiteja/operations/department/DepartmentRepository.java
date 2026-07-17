package com.saiteja.operations.department;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface DepartmentRepository
        extends JpaRepository<Department, Long>, JpaSpecificationExecutor<Department> {

    Optional<Department> findByDepartmentNumber(String departmentNumber);

    boolean existsByDepartmentNameIgnoreCase(String departmentName);

    boolean existsByDepartmentNumber(String departmentNumber);

    boolean existsByDepartmentNameIgnoreCaseAndIdNot(String departmentName, Long id);
}
