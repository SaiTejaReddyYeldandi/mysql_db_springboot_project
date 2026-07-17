package com.saiteja.operations.server;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import java.util.List;

import com.saiteja.operations.common.error.InvalidRequestException;
import com.saiteja.operations.department.DepartmentRepository;
import com.saiteja.operations.employee.EmployeeRepository;
import com.saiteja.operations.scanjob.ScanJobTargetRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServerServiceTest {

    private ServerService serverService;

    @BeforeEach
    void setUp() {
        serverService = new ServerService(
            mock(ServerRepository.class),
            mock(EmployeeRepository.class),
            mock(DepartmentRepository.class),
            mock(ScanJobTargetRepository.class),
            new ServerMapper()
        );
    }

    @Test
    void rejectsUnsupportedServerSortFields() {
        assertThatThrownBy(() -> serverService.search(
            null, null, null, null, null, null, null,
            0, 20, "rootPassword", "asc"))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessageContaining("Unsupported sort field");
    }

    @Test
    void rejectsHardwareOutsideTheDatabaseAllowlist() {
        var request = new ServerCreateRequest(
            "invalid-hardware", "10.94.0.1", ServerEnvironment.TEST,
            "Ubuntu 24.04", "eu-west", (short) 3, (short) 12,
            930001, "d005", null);

        assertThatThrownBy(() -> serverService.create(request))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessageContaining("CPU cores must be one of");
    }

    @Test
    void rejectsDuplicateIdsBeforeExecutingABatchTransition() {
        var request = new ServerBatchLifecycleRequest(
            List.of(new ServerVersionRequest(1L, 0L), new ServerVersionRequest(1L, 0L)),
            ServerLifecycleStatus.ONLINE);

        assertThatThrownBy(() -> serverService.changeLifecycles(request))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage("Server batch contains duplicate ID 1");
    }
}
