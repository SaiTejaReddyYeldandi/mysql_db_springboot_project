package com.saiteja.operations.scanjob;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.InetAddress;
import java.net.UnknownHostException;

import org.springframework.stereotype.Component;

@Component
public class ScanJobMapper {

    public ScanJobResponse toResponse(ScanJob job) {
        var requester = job.getRequestedBy();
        var department = job.getDepartment();
        return new ScanJobResponse(
            job.getId(),
            job.getJobReference(),
            requester.getExternalEmployeeNumber(),
            requester.getFirstName() + " " + requester.getLastName(),
            department.getDepartmentNumber(),
            department.getDepartmentName(),
            job.getStatus(),
            job.getTotalTargets(),
            job.getCompletedTargets(),
            job.getSuccessfulTargets(),
            job.getFailedTargets(),
            progress(job.getCompletedTargets(), job.getTotalTargets()),
            job.getRetryOf() == null ? null : job.getRetryOf().getId(),
            job.getStartedAt(),
            job.getFinishedAt(),
            job.getVersion(),
            job.getCreatedAt(),
            job.getUpdatedAt()
        );
    }

    public ScanProgressResponse toProgressResponse(ScanJob job) {
        return new ScanProgressResponse(
            job.getId(),
            job.getJobReference(),
            job.getStatus(),
            job.getTotalTargets(),
            job.getCompletedTargets(),
            job.getSuccessfulTargets(),
            job.getFailedTargets(),
            progress(job.getCompletedTargets(), job.getTotalTargets()),
            job.getStatus() != ScanJobStatus.RUNNING,
            job.getStartedAt(),
            job.getFinishedAt(),
            job.getVersion()
        );
    }

    public ScanTargetResponse toTargetResponse(ScanJobTarget target) {
        var server = target.getServer();
        return new ScanTargetResponse(
            target.getId(),
            server.getId(),
            server.getHostname(),
            formatIpAddress(server.getIpAddress()),
            target.getTargetSequence(),
            target.getStatus(),
            target.getAttemptCount(),
            target.getStartedAt(),
            target.getFinishedAt()
        );
    }

    public ScanResultResponse toResultResponse(ScanResult result) {
        var target = result.getScanTarget();
        var server = target.getServer();
        return new ScanResultResponse(
            result.getId(), target.getId(), server.getId(), server.getHostname(),
            result.getOutcome(), result.getRiskScore(), result.getCriticalFindings(),
            result.getHighFindings(), result.getMediumFindings(), result.getLowFindings(),
            result.getDurationMs(), result.getScannedAt()
        );
    }

    public ScanErrorResponse toErrorResponse(ScanError error) {
        var target = error.getScanTarget();
        var server = target.getServer();
        return new ScanErrorResponse(
            error.getId(), target.getId(), server.getId(), server.getHostname(),
            error.getErrorCode(), error.getErrorMessage(), error.isRetryable(),
            error.getOccurredAt()
        );
    }

    public ScanProgressEventResponse toProgressEventResponse(ScanProgressEvent event) {
        return new ScanProgressEventResponse(
            event.getId(), event.getEventSequence(), event.getCompletedTargets(),
            event.getTotalTargets(), progress(event.getCompletedTargets(), event.getTotalTargets()),
            event.getStatus(), event.getRecordedAt()
        );
    }

    private BigDecimal progress(int completed, int total) {
        if (total == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return BigDecimal.valueOf(completed)
            .multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }

    private String formatIpAddress(byte[] address) {
        try {
            return address == null ? null : InetAddress.getByAddress(address).getHostAddress();
        }
        catch (UnknownHostException exception) {
            throw new IllegalStateException("Database contains an invalid binary IP address", exception);
        }
    }
}
