package com.saiteja.operations.employee;

import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface EmployeeRepository
        extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {

    Optional<Employee> findByExternalEmployeeNumber(Integer externalEmployeeNumber);

    Optional<Employee> findByEmailIgnoreCase(String email);

    boolean existsByExternalEmployeeNumber(Integer externalEmployeeNumber);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    long countByStatus(EmploymentStatus status);

    long countByDepartmentIsNull();

    Page<Employee> findByDepartmentId(Long departmentId, Pageable pageable);

    long countByDepartmentId(Long departmentId);

    long countByDepartmentIdAndStatus(Long departmentId, EmploymentStatus status);

    @Query("""
        select department.departmentNumber as departmentNumber,
               department.departmentName as departmentName,
               count(employee.id) as employeeCount
        from Employee employee
        join employee.department department
        group by department.id, department.departmentNumber, department.departmentName
        order by department.departmentNumber
        """)
    List<DepartmentEmployeeCountView> countEmployeesByDepartment();

    interface DepartmentEmployeeCountView {
        String getDepartmentNumber();

        String getDepartmentName();

        long getEmployeeCount();
    }
}
