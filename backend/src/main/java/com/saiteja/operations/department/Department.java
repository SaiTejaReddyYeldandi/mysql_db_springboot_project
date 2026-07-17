package com.saiteja.operations.department;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "application_departments")
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "department_number", nullable = false, unique = true, length = 4)
    private String departmentNumber;

    @Column(name = "department_name", nullable = false, unique = true, length = 100)
    private String departmentName;

    @Enumerated(EnumType.STRING)
    @Column(name = "department_status", nullable = false, length = 20)
    private DepartmentStatus status;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected Department() {
    }

    public static Department create(String departmentNumber, String departmentName) {
        var department = new Department();
        department.departmentNumber = departmentNumber;
        department.departmentName = departmentName;
        department.status = DepartmentStatus.ACTIVE;
        return department;
    }

    public void updateName(String departmentName) {
        this.departmentName = departmentName;
    }

    public void changeStatus(DepartmentStatus status) {
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public String getDepartmentNumber() {
        return departmentNumber;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public DepartmentStatus getStatus() {
        return status;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
