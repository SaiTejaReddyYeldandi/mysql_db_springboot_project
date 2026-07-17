package com.saiteja.operations.scanjob;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import com.saiteja.operations.common.error.InvalidRequestException;
import com.saiteja.operations.department.DepartmentRepository;
import com.saiteja.operations.employee.EmployeeRepository;
import com.saiteja.operations.server.ServerRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ScanJobServiceTest {

    private ScanJobService scanJobService;

    @BeforeEach
    void setUp() {
        scanJobService = new ScanJobService(
            mock(ScanJobRepository.class),
            mock(ScanJobTargetRepository.class),
            mock(ScanResultRepository.class),
            mock(ScanErrorRepository.class),
            mock(ScanProgressEventRepository.class),
            mock(EmployeeRepository.class),
            mock(DepartmentRepository.class),
            mock(ServerRepository.class),
            mock(ScanPersistenceService.class),
            mock(ScanExecutionCoordinator.class),
            new ScanJobMapper(),
            Clock.fixed(Instant.parse("2026-07-17T17:00:00Z"), ZoneOffset.UTC)
        );
    }

    @Test
    void rejectsUnsupportedScanJobSortFields() {
        assertThatThrownBy(() -> scanJobService.search(
            null, null, null, null, null, 0, 20, "secret", "asc"))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessageContaining("Unsupported sort field");
    }

    @Test
    void rejectsDuplicateServerIdsBeforeCreatingAJob() {
        var request = new ScanJobCreateRequest(940001, "d005", List.of(1L, 1L));

        assertThatThrownBy(() -> scanJobService.create(request))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage("Scan request contains duplicate server ID 1");
    }

    @Test
    void rejectsDuplicateJobIdsBeforeBatchCancellation() {
        var request = new ScanJobBatchCancelRequest(List.of(2L, 2L));

        assertThatThrownBy(() -> scanJobService.cancelBatch(request))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage("Scan cancellation batch contains duplicate job ID 2");
    }
}
