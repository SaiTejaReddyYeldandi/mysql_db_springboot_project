package com.saiteja.operations.scanjob;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "scan_errors")
public class ScanError {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scan_target_id", nullable = false, unique = true)
    private ScanJobTarget scanTarget;

    @Column(name = "error_code", nullable = false, length = 50)
    private String errorCode;

    @Column(name = "error_message", nullable = false, length = 500)
    private String errorMessage;

    @Column(nullable = false)
    private boolean retryable;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected ScanError() {
    }

    public static ScanError create(ScanJobTarget target, String errorCode,
                                   String errorMessage, boolean retryable,
                                   Instant occurredAt) {
        var error = new ScanError();
        error.scanTarget = target;
        error.errorCode = errorCode;
        error.errorMessage = errorMessage;
        error.retryable = retryable;
        error.occurredAt = occurredAt;
        return error;
    }

    public Long getId() {
        return id;
    }

    public ScanJobTarget getScanTarget() {
        return scanTarget;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public boolean isRetryable() {
        return retryable;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
