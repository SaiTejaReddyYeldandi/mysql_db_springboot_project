package com.saiteja.operations.scanjob;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ScanJobTargetRepository extends JpaRepository<ScanJobTarget, Long> {

    Page<ScanJobTarget> findByScanJobId(Long scanJobId, Pageable pageable);

    long countByScanJobId(Long scanJobId);

    long countByServerId(Long serverId);

    List<ScanJobTarget> findAllByScanJobIdOrderByTargetSequenceAsc(Long scanJobId);

    List<ScanJobTarget> findByScanJobIdAndStatusIn(
        Long scanJobId, Collection<ScanTargetStatus> statuses);
}
