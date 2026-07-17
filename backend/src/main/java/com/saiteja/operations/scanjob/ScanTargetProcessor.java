package com.saiteja.operations.scanjob;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ScanTargetProcessor {

    private final ScanPersistenceService persistenceService;
    private final long simulatedDelayMs;

    public ScanTargetProcessor(ScanPersistenceService persistenceService,
                               @Value("${app.scan.simulated-delay-ms:10}") long simulatedDelayMs) {
        this.persistenceService = persistenceService;
        this.simulatedDelayMs = simulatedDelayMs;
    }

    public void process(Long targetId) {
        var work = persistenceService.claimTarget(targetId);
        if (work.isEmpty()) {
            return;
        }
        if (simulatedDelayMs > 0) {
            try {
                Thread.sleep(simulatedDelayMs);
            }
            catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        persistenceService.completeTarget(work.orElseThrow());
    }
}
