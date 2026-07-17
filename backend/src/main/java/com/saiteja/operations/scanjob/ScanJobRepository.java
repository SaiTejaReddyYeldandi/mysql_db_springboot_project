package com.saiteja.operations.scanjob;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface ScanJobRepository
        extends JpaRepository<ScanJob, Long>, JpaSpecificationExecutor<ScanJob> {

    Optional<ScanJob> findByJobReference(String jobReference);

    boolean existsByJobReference(String jobReference);

    long countByDepartmentId(Long departmentId);

    long countByDepartmentIdAndStatus(Long departmentId, ScanJobStatus status);

    long countByStatus(ScanJobStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select job from ScanJob job where job.id = :id")
    Optional<ScanJob> findByIdForUpdate(@Param("id") Long id);

    @Query("select coalesce(sum(job.totalTargets), 0) from ScanJob job")
    long sumTotalTargets();

    @Query("select coalesce(sum(job.successfulTargets), 0) from ScanJob job")
    long sumSuccessfulTargets();

    @Query("select coalesce(sum(job.failedTargets), 0) from ScanJob job")
    long sumFailedTargets();

    @Query(value = """
        SELECT COALESCE(AVG(TIMESTAMPDIFF(MICROSECOND, started_at, finished_at) / 1000.0), 0)
        FROM scan_jobs
        WHERE finished_at IS NOT NULL
        """, nativeQuery = true)
    double averageFinishedDurationMs();
}
