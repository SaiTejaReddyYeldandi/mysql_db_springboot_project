package com.saiteja.operations.scanjob;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ScanProgressEventRepository extends JpaRepository<ScanProgressEvent, Long> {

    List<ScanProgressEvent> findByScanJobIdOrderByEventSequenceAsc(Long scanJobId);

    Optional<ScanProgressEvent> findFirstByScanJobIdOrderByEventSequenceDesc(Long scanJobId);

    Page<ScanProgressEvent> findByScanJobId(Long scanJobId, Pageable pageable);
}
