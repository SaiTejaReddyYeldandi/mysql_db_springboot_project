package com.saiteja.operations.scanjob;

import java.time.Instant;

import com.saiteja.operations.server.Server;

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

@Entity
@Table(name = "scan_job_targets")
public class ScanJobTarget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scan_job_id", nullable = false)
    private ScanJob scanJob;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "server_id", nullable = false)
    private Server server;

    @Column(name = "target_sequence", nullable = false)
    private Short targetSequence;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ScanTargetStatus status;

    @Column(name = "attempt_count", nullable = false)
    private Short attemptCount;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    protected ScanJobTarget() {
    }

    public static ScanJobTarget create(ScanJob scanJob, Server server, short targetSequence) {
        var target = new ScanJobTarget();
        target.scanJob = scanJob;
        target.server = server;
        target.targetSequence = targetSequence;
        target.status = ScanTargetStatus.PENDING;
        target.attemptCount = 0;
        return target;
    }

    public void start(Instant startedAt) {
        status = ScanTargetStatus.RUNNING;
        attemptCount++;
        this.startedAt = startedAt;
    }

    public void succeed(Instant finishedAt) {
        status = ScanTargetStatus.SUCCEEDED;
        this.finishedAt = finishedAt;
    }

    public void fail(Instant finishedAt) {
        status = ScanTargetStatus.FAILED;
        this.finishedAt = finishedAt;
    }

    public void cancel(Instant finishedAt) {
        status = ScanTargetStatus.CANCELLED;
        this.finishedAt = finishedAt;
    }

    public Long getId() {
        return id;
    }

    public ScanJob getScanJob() {
        return scanJob;
    }

    public Server getServer() {
        return server;
    }

    public Short getTargetSequence() {
        return targetSequence;
    }

    public ScanTargetStatus getStatus() {
        return status;
    }

    public Short getAttemptCount() {
        return attemptCount;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }
}
