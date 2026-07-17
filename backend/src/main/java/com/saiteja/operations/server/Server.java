package com.saiteja.operations.server;

import java.time.Instant;

import com.saiteja.operations.department.Department;
import com.saiteja.operations.employee.Employee;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "servers")
public class Server {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String hostname;

    @Column(name = "ip_address", nullable = false, unique = true, length = 16)
    private byte[] ipAddress;

    @Convert(converter = ServerEnvironmentConverter.class)
    @Column(nullable = false, length = 20)
    private ServerEnvironment environment;

    @Column(name = "operating_system", nullable = false, length = 50)
    private String operatingSystem;

    @Column(nullable = false, length = 30)
    private String region;

    @Convert(converter = ServerLifecycleStatusConverter.class)
    @Column(name = "lifecycle_status", nullable = false, length = 20)
    private ServerLifecycleStatus lifecycleStatus;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "cpu_cores", nullable = false)
    private Short cpuCores;

    @Column(name = "memory_gb", nullable = false)
    private Short memoryGb;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_employee_number", referencedColumnName = "external_employee_number",
        nullable = false)
    private Employee owner;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_number", referencedColumnName = "department_number",
        nullable = false)
    private Department department;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    @Column(name = "source_system", nullable = false, length = 50)
    private String sourceSystem;

    @Column(name = "source_seed", nullable = false, length = 100)
    private String sourceSeed;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected Server() {
    }

    public static Server create(String hostname, byte[] ipAddress,
                                ServerEnvironment environment, String operatingSystem,
                                String region, Short cpuCores, Short memoryGb,
                                Employee owner, Department department, Instant lastSeenAt) {
        var server = new Server();
        server.hostname = hostname;
        server.ipAddress = ipAddress.clone();
        server.environment = environment;
        server.operatingSystem = operatingSystem;
        server.region = region;
        server.lifecycleStatus = ServerLifecycleStatus.PROVISIONING;
        server.active = true;
        server.cpuCores = cpuCores;
        server.memoryGb = memoryGb;
        server.owner = owner;
        server.department = department;
        server.lastSeenAt = lastSeenAt;
        server.sourceSystem = "portfolio-api";
        server.sourceSeed = "api-registration";
        return server;
    }

    public void updateDetails(String hostname, byte[] ipAddress,
                              ServerEnvironment environment, String operatingSystem,
                              String region, Short cpuCores, Short memoryGb,
                              Employee owner, Department department, Instant lastSeenAt) {
        this.hostname = hostname;
        this.ipAddress = ipAddress.clone();
        this.environment = environment;
        this.operatingSystem = operatingSystem;
        this.region = region;
        this.cpuCores = cpuCores;
        this.memoryGb = memoryGb;
        this.owner = owner;
        this.department = department;
        this.lastSeenAt = lastSeenAt;
    }

    public void changeActivation(boolean active) {
        this.active = active;
    }

    public void changeLifecycle(ServerLifecycleStatus lifecycleStatus) {
        this.lifecycleStatus = lifecycleStatus;
        if (lifecycleStatus == ServerLifecycleStatus.RETIRED) {
            this.active = false;
        }
    }

    public Long getId() {
        return id;
    }

    public String getHostname() {
        return hostname;
    }

    public byte[] getIpAddress() {
        return ipAddress == null ? null : ipAddress.clone();
    }

    public ServerEnvironment getEnvironment() {
        return environment;
    }

    public String getOperatingSystem() {
        return operatingSystem;
    }

    public String getRegion() {
        return region;
    }

    public ServerLifecycleStatus getLifecycleStatus() {
        return lifecycleStatus;
    }

    public boolean isActive() {
        return active;
    }

    public Short getCpuCores() {
        return cpuCores;
    }

    public Short getMemoryGb() {
        return memoryGb;
    }

    public Employee getOwner() {
        return owner;
    }

    public Department getDepartment() {
        return department;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }

    public String getSourceSystem() {
        return sourceSystem;
    }

    public String getSourceSeed() {
        return sourceSeed;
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
