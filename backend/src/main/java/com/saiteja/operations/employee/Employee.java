package com.saiteja.operations.employee;

import java.time.Instant;
import java.time.LocalDate;

import com.saiteja.operations.department.Department;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "application_employees")
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_employee_number", nullable = false, unique = true)
    private Integer externalEmployeeNumber;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "hire_date", nullable = false)
    private LocalDate hireDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_status", nullable = false, length = 20)
    private EmploymentStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_number", referencedColumnName = "department_number")
    private Department department;

    @Column(name = "job_title", length = 100)
    private String jobTitle;

    @Column(name = "source_system", nullable = false, length = 50)
    private String sourceSystem;

    @Column(name = "source_updated_at")
    private Instant sourceUpdatedAt;

    @Column(name = "synchronized_at", nullable = false)
    private Instant synchronizedAt;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected Employee() {
    }

    public static Employee create(Integer externalEmployeeNumber, String firstName, String lastName,
                                  String email, LocalDate hireDate, Department department,
                                  String jobTitle, Instant now) {
        var employee = new Employee();
        employee.externalEmployeeNumber = externalEmployeeNumber;
        employee.firstName = firstName;
        employee.lastName = lastName;
        employee.email = email;
        employee.hireDate = hireDate;
        employee.status = EmploymentStatus.ACTIVE;
        employee.department = department;
        employee.jobTitle = jobTitle;
        employee.sourceSystem = "APPLICATION";
        employee.synchronizedAt = now;
        return employee;
    }

    public void updateDetails(String firstName, String lastName, String email,
                              LocalDate hireDate, String jobTitle, Instant now) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.hireDate = hireDate;
        this.jobTitle = jobTitle;
        this.synchronizedAt = now;
    }

    public void changeStatus(EmploymentStatus status, Instant now) {
        this.status = status;
        this.synchronizedAt = now;
    }

    public void transferTo(Department department, Instant now) {
        this.department = department;
        this.synchronizedAt = now;
    }

    public Long getId() {
        return id;
    }

    public Integer getExternalEmployeeNumber() {
        return externalEmployeeNumber;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getEmail() {
        return email;
    }

    public LocalDate getHireDate() {
        return hireDate;
    }

    public EmploymentStatus getStatus() {
        return status;
    }

    public Department getDepartment() {
        return department;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public String getSourceSystem() {
        return sourceSystem;
    }

    public Instant getSourceUpdatedAt() {
        return sourceUpdatedAt;
    }

    public Instant getSynchronizedAt() {
        return synchronizedAt;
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
