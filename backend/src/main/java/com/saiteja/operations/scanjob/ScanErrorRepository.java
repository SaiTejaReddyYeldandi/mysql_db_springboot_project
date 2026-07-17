package com.saiteja.operations.scanjob;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ScanErrorRepository extends JpaRepository<ScanError, Long> {

    @Query("select error from ScanError error where error.scanTarget.scanJob.id = :scanJobId")
    Page<ScanError> findByScanJobId(@Param("scanJobId") Long scanJobId, Pageable pageable);
}
