package com.saiteja.operations.scanjob;

import java.math.BigDecimal;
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
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Entity
@Table(name = "scan_results")
public class ScanResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scan_target_id", nullable = false, unique = true)
    private ScanJobTarget scanTarget;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ScanOutcome outcome;

    @Column(name = "risk_score", precision = 5, scale = 2)
    private BigDecimal riskScore;

    @Column(name = "critical_findings", nullable = false)
    private Short criticalFindings;

    @Column(name = "high_findings", nullable = false)
    private Short highFindings;

    @Column(name = "medium_findings", nullable = false)
    private Short mediumFindings;

    @Column(name = "low_findings", nullable = false)
    private Short lowFindings;

    @Column(name = "duration_ms", nullable = false)
    private Integer durationMs;

    @Column(name = "scanned_at", nullable = false)
    private Instant scannedAt;

    protected ScanResult() {
    }

    public static ScanResult success(ScanJobTarget target, BigDecimal riskScore,
                                     short criticalFindings, short highFindings,
                                     short mediumFindings, short lowFindings,
                                     int durationMs, Instant scannedAt) {
        return create(target, ScanOutcome.SUCCESS, riskScore, criticalFindings,
            highFindings, mediumFindings, lowFindings, durationMs, scannedAt);
    }

    public static ScanResult failure(ScanJobTarget target, int durationMs, Instant scannedAt) {
        return create(target, ScanOutcome.FAILED, null,
            (short) 0, (short) 0, (short) 0, (short) 0, durationMs, scannedAt);
    }

    private static ScanResult create(ScanJobTarget target, ScanOutcome outcome,
                                     BigDecimal riskScore, short criticalFindings,
                                     short highFindings, short mediumFindings,
                                     short lowFindings, int durationMs, Instant scannedAt) {
        var result = new ScanResult();
        result.scanTarget = target;
        result.outcome = outcome;
        result.riskScore = riskScore;
        result.criticalFindings = criticalFindings;
        result.highFindings = highFindings;
        result.mediumFindings = mediumFindings;
        result.lowFindings = lowFindings;
        result.durationMs = durationMs;
        result.scannedAt = scannedAt;
        return result;
    }

    public Long getId() {
        return id;
    }

    public ScanJobTarget getScanTarget() {
        return scanTarget;
    }

    public ScanOutcome getOutcome() {
        return outcome;
    }

    public BigDecimal getRiskScore() {
        return riskScore;
    }

    public Short getCriticalFindings() {
        return criticalFindings;
    }

    public Short getHighFindings() {
        return highFindings;
    }

    public Short getMediumFindings() {
        return mediumFindings;
    }

    public Short getLowFindings() {
        return lowFindings;
    }

    public Integer getDurationMs() {
        return durationMs;
    }

    public Instant getScannedAt() {
        return scannedAt;
    }
}
