package com.saiteja.operations.scanjob;

import java.time.Instant;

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
@Table(name = "scan_progress_events")
public class ScanProgressEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scan_job_id", nullable = false)
    private ScanJob scanJob;

    @Column(name = "event_sequence", nullable = false)
    private Short eventSequence;

    @Column(name = "completed_targets", nullable = false)
    private Integer completedTargets;

    @Column(name = "total_targets", nullable = false)
    private Integer totalTargets;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ScanJobStatus status;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    protected ScanProgressEvent() {
    }

    public static ScanProgressEvent create(ScanJob scanJob, short eventSequence,
                                           Instant recordedAt) {
        var event = new ScanProgressEvent();
        event.scanJob = scanJob;
        event.eventSequence = eventSequence;
        event.completedTargets = scanJob.getCompletedTargets();
        event.totalTargets = scanJob.getTotalTargets();
        event.status = scanJob.getStatus();
        event.recordedAt = recordedAt;
        return event;
    }

    public Long getId() {
        return id;
    }

    public ScanJob getScanJob() {
        return scanJob;
    }

    public Short getEventSequence() {
        return eventSequence;
    }

    public Integer getCompletedTargets() {
        return completedTargets;
    }

    public Integer getTotalTargets() {
        return totalTargets;
    }

    public ScanJobStatus getStatus() {
        return status;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }
}
