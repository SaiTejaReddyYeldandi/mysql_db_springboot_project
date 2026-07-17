package com.saiteja.operations.scanjob;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ScanResultRepository extends JpaRepository<ScanResult, Long> {

    @Query("select result from ScanResult result where result.scanTarget.scanJob.id = :scanJobId")
    Page<ScanResult> findByScanJobId(@Param("scanJobId") Long scanJobId, Pageable pageable);
}
