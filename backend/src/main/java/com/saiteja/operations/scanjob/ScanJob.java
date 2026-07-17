package com.saiteja.operations.scanjob;

import java.math.BigDecimal;
import java.time.Instant;

import com.saiteja.operations.department.Department;
import com.saiteja.operations.employee.Employee;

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
@Table(name = "scan_jobs")
public class ScanJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "job_reference", nullable = false, unique = true, length = 30)
    private String jobReference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requested_by_employee_number",
        referencedColumnName = "external_employee_number", nullable = false)
    private Employee requestedBy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_number", referencedColumnName = "department_number",
        nullable = false)
    private Department department;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ScanJobStatus status;

    @Column(name = "total_targets", nullable = false)
    private Integer totalTargets;

    @Column(name = "completed_targets", nullable = false)
    private Integer completedTargets;

    @Column(name = "successful_targets", nullable = false)
    private Integer successfulTargets;

    @Column(name = "failed_targets", nullable = false)
    private Integer failedTargets;

    @Column(name = "progress_percentage", nullable = false, insertable = false, updatable = false,
        precision = 5, scale = 2)
    private BigDecimal progressPercentage;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "retry_of_job_id")
    private ScanJob retryOf;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected ScanJob() {
    }

    public static ScanJob create(String jobReference, Employee requestedBy,
                                 Department department, int totalTargets,
                                 ScanJob retryOf, Instant startedAt) {
        var job = new ScanJob();
        job.jobReference = jobReference;
        job.requestedBy = requestedBy;
        job.department = department;
        job.status = ScanJobStatus.RUNNING;
        job.totalTargets = totalTargets;
        job.completedTargets = 0;
        job.successfulTargets = 0;
        job.failedTargets = 0;
        job.retryOf = retryOf;
        job.startedAt = startedAt;
        return job;
    }

    public void recordSuccess(Instant completedAt) {
        completedTargets++;
        successfulTargets++;
        finishWhenAllTargetsComplete(completedAt);
    }

    public void recordFailure(Instant completedAt) {
        completedTargets++;
        failedTargets++;
        finishWhenAllTargetsComplete(completedAt);
    }

    public void cancel(Instant cancelledAt) {
        status = ScanJobStatus.CANCELLED;
        finishedAt = cancelledAt;
    }

    public void failIncompleteExecution(Instant failedAt) {
        status = successfulTargets > 0 ? ScanJobStatus.PARTIAL : ScanJobStatus.FAILED;
        finishedAt = failedAt;
    }

    private void finishWhenAllTargetsComplete(Instant completedAt) {
        if (completedTargets.equals(totalTargets)) {
            status = failedTargets == 0
                ? ScanJobStatus.COMPLETED
                : successfulTargets == 0 ? ScanJobStatus.FAILED : ScanJobStatus.PARTIAL;
            finishedAt = completedAt;
        }
    }

    public Long getId() {
        return id;
    }

    public String getJobReference() {
        return jobReference;
    }

    public Employee getRequestedBy() {
        return requestedBy;
    }

    public Department getDepartment() {
        return department;
    }

    public ScanJobStatus getStatus() {
        return status;
    }

    public Integer getTotalTargets() {
        return totalTargets;
    }

    public Integer getCompletedTargets() {
        return completedTargets;
    }

    public Integer getSuccessfulTargets() {
        return successfulTargets;
    }

    public Integer getFailedTargets() {
        return failedTargets;
    }

    public BigDecimal getProgressPercentage() {
        return progressPercentage;
    }

    public ScanJob getRetryOf() {
        return retryOf;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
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
