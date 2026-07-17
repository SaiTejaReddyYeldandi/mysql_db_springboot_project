package com.saiteja.operations.employee;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import com.saiteja.operations.common.error.InvalidRequestException;
import com.saiteja.operations.department.DepartmentRepository;
import com.saiteja.operations.server.ServerRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EmployeeServiceTest {

    private EmployeeService employeeService;

    @BeforeEach
    void setUp() {
        employeeService = new EmployeeService(
            mock(EmployeeRepository.class),
            mock(DepartmentRepository.class),
            mock(ServerRepository.class),
            new EmployeeMapper(),
            Clock.fixed(Instant.parse("2026-07-17T12:00:00Z"), ZoneOffset.UTC)
        );
    }

    @Test
    void rejectsUnsupportedEmployeeSortFields() {
        assertThatThrownBy(() -> employeeService.search(
            null, null, null, null, 0, 20, "password", "asc"))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessageContaining("Unsupported sort field");
    }

    @Test
    void rejectsPageSizesAboveTheDocumentedLimit() {
        assertThatThrownBy(() -> employeeService.search(
            null, null, null, null, 0, 101, "id", "asc"))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage("Page size must be between 1 and 100");
    }

    @Test
    void rejectsDuplicateIdsBeforeExecutingABatchUpdate() {
        var request = new EmployeeBatchStatusRequest(
            List.of(new EmployeeVersionRequest(1L, 0L), new EmployeeVersionRequest(1L, 0L)),
            EmploymentStatus.INACTIVE
        );

        assertThatThrownBy(() -> employeeService.changeStatuses(request))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage("Employee batch contains duplicate ID 1");
    }
}
