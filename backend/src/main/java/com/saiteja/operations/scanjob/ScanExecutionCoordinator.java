package com.saiteja.operations.scanjob;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class ScanExecutionCoordinator {

    private final ScanJobTargetRepository targetRepository;
    private final ScanTargetProcessor targetProcessor;
    private final ScanPersistenceService persistenceService;
    private final Executor scanTaskExecutor;

    public ScanExecutionCoordinator(ScanJobTargetRepository targetRepository,
                                    ScanTargetProcessor targetProcessor,
                                    ScanPersistenceService persistenceService,
                                    @Qualifier("scanTaskExecutor") Executor scanTaskExecutor) {
        this.targetRepository = targetRepository;
        this.targetProcessor = targetProcessor;
        this.persistenceService = persistenceService;
        this.scanTaskExecutor = scanTaskExecutor;
    }

    @Async("scanTaskExecutor")
    public CompletableFuture<Void> execute(Long jobId) {
        var futures = targetRepository.findAllByScanJobIdOrderByTargetSequenceAsc(jobId).stream()
            .map(target -> CompletableFuture.runAsync(
                () -> targetProcessor.process(target.getId()), scanTaskExecutor))
            .toArray(CompletableFuture[]::new);
        try {
            CompletableFuture.allOf(futures).join();
        }
        finally {
            persistenceService.finalizeExecution(jobId);
        }
        return CompletableFuture.completedFuture(null);
    }
}
