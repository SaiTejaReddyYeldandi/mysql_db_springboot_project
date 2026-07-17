package com.saiteja.operations.scanjob;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.saiteja.operations.common.error.ResourceConflictException;
import com.saiteja.operations.common.error.ResourceNotFoundException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScanPersistenceService {

    private static final int PROGRESS_EVENT_INTERVAL = 10;

    private final ScanJobRepository scanJobRepository;
    private final ScanJobTargetRepository targetRepository;
    private final ScanResultRepository resultRepository;
    private final ScanErrorRepository errorRepository;
    private final ScanProgressEventRepository progressEventRepository;
    private final Clock clock;

    @Autowired
    public ScanPersistenceService(ScanJobRepository scanJobRepository,
                                  ScanJobTargetRepository targetRepository,
                                  ScanResultRepository resultRepository,
                                  ScanErrorRepository errorRepository,
                                  ScanProgressEventRepository progressEventRepository) {
        this(scanJobRepository, targetRepository, resultRepository, errorRepository,
            progressEventRepository, Clock.systemUTC());
    }

    ScanPersistenceService(ScanJobRepository scanJobRepository,
                           ScanJobTargetRepository targetRepository,
                           ScanResultRepository resultRepository,
                           ScanErrorRepository errorRepository,
                           ScanProgressEventRepository progressEventRepository,
                           Clock clock) {
        this.scanJobRepository = scanJobRepository;
        this.targetRepository = targetRepository;
        this.resultRepository = resultRepository;
        this.errorRepository = errorRepository;
        this.progressEventRepository = progressEventRepository;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<ScanWork> claimTarget(Long targetId) {
        var target = targetRepository.findById(targetId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Scan target " + targetId + " was not found"));
        if (target.getStatus() != ScanTargetStatus.PENDING
                || target.getScanJob().getStatus() != ScanJobStatus.RUNNING) {
            return Optional.empty();
        }
        target.start(Instant.now(clock));
        return Optional.of(new ScanWork(target.getId(), target.getServer().getId()));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void completeTarget(ScanWork work) {
        var target = targetRepository.findById(work.targetId())
            .orElseThrow(() -> new ResourceNotFoundException(
                "Scan target " + work.targetId() + " was not found"));
        var job = scanJobRepository.findByIdForUpdate(target.getScanJob().getId())
            .orElseThrow(() -> new ResourceNotFoundException("Scan job was not found"));
        var now = Instant.now(clock);

        if (target.getStatus() != ScanTargetStatus.RUNNING) {
            return;
        }
        if (job.getStatus() != ScanJobStatus.RUNNING) {
            target.cancel(now);
            return;
        }

        var durationMs = 25 + Math.toIntExact(work.serverId() % 200);
        if (work.serverId() % 10 == 0) {
            target.fail(now);
            resultRepository.save(ScanResult.failure(target, durationMs, now));
            errorRepository.save(ScanError.create(
                target,
                "DEMO_CONNECTION_TIMEOUT",
                "Deterministic portfolio scan could not reach the fictional server",
                true,
                now
            ));
            job.recordFailure(now);
        }
        else {
            target.succeed(now);
            var riskScore = BigDecimal.valueOf(work.serverId() % 100).setScale(2);
            resultRepository.save(ScanResult.success(
                target,
                riskScore,
                (short) (work.serverId() % 2),
                (short) (work.serverId() % 4),
                (short) (work.serverId() % 7),
                (short) (work.serverId() % 11),
                durationMs,
                now
            ));
            job.recordSuccess(now);
        }

        if (job.getCompletedTargets() % PROGRESS_EVENT_INTERVAL == 0
                || job.getStatus() != ScanJobStatus.RUNNING) {
            recordProgressEvent(job, now);
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void finalizeExecution(Long jobId) {
        var job = scanJobRepository.findByIdForUpdate(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("Scan job " + jobId + " was not found"));
        if (job.getStatus() != ScanJobStatus.RUNNING) {
            return;
        }
        if (job.getCompletedTargets().equals(job.getTotalTargets())) {
            return;
        }

        var now = Instant.now(clock);
        job.failIncompleteExecution(now);
        cancelUnfinishedTargets(jobId, now);
        recordProgressEvent(job, now);
    }

    @Transactional
    public ScanJob cancelJob(Long jobId) {
        var job = scanJobRepository.findByIdForUpdate(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("Scan job " + jobId + " was not found"));
        ensureRunning(job);
        cancelLockedJob(job, Instant.now(clock));
        scanJobRepository.flush();
        return job;
    }

    @Transactional
    public void cancelJobs(List<Long> jobIds) {
        var jobs = jobIds.stream().sorted().map(id -> scanJobRepository.findByIdForUpdate(id)
            .orElseThrow(() -> new ResourceNotFoundException("Scan job " + id + " was not found")))
            .toList();
        jobs.forEach(this::ensureRunning);

        var now = Instant.now(clock);
        jobs.forEach(job -> cancelLockedJob(job, now));
        scanJobRepository.flush();
    }

    private void cancelLockedJob(ScanJob job, Instant now) {
        job.cancel(now);
        cancelUnfinishedTargets(job.getId(), now);
        recordProgressEvent(job, now);
    }

    private void cancelUnfinishedTargets(Long jobId, Instant now) {
        targetRepository.findByScanJobIdAndStatusIn(
            jobId, List.of(ScanTargetStatus.PENDING, ScanTargetStatus.RUNNING))
            .forEach(target -> target.cancel(now));
    }

    private void recordProgressEvent(ScanJob job, Instant now) {
        var lastSequence = progressEventRepository
            .findFirstByScanJobIdOrderByEventSequenceDesc(job.getId())
            .map(ScanProgressEvent::getEventSequence)
            .orElse((short) 0);
        progressEventRepository.save(
            ScanProgressEvent.create(job, (short) (lastSequence + 1), now));
    }

    private void ensureRunning(ScanJob job) {
        if (job.getStatus() != ScanJobStatus.RUNNING) {
            throw new ResourceConflictException(
                "Scan job " + job.getId() + " is " + job.getStatus() + " and cannot be cancelled");
        }
    }

    public record ScanWork(Long targetId, Long serverId) {
    }
}
