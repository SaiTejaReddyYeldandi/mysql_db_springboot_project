package com.saiteja.operations.department;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.saiteja.operations.common.error.InvalidRequestException;
import com.saiteja.operations.common.error.ResourceConflictException;
import com.saiteja.operations.employee.EmployeeRepository;
import com.saiteja.operations.employee.EmploymentStatus;
import com.saiteja.operations.scanjob.ScanJobRepository;
import com.saiteja.operations.scanjob.ScanJobStatus;
import com.saiteja.operations.server.ServerRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DepartmentServiceTest {

    private DepartmentRepository departmentRepository;
    private EmployeeRepository employeeRepository;
    private ServerRepository serverRepository;
    private ScanJobRepository scanJobRepository;
    private DepartmentService departmentService;

    @BeforeEach
    void setUp() {
        departmentRepository = mock(DepartmentRepository.class);
        employeeRepository = mock(EmployeeRepository.class);
        serverRepository = mock(ServerRepository.class);
        scanJobRepository = mock(ScanJobRepository.class);
        departmentService = new DepartmentService(
            departmentRepository,
            employeeRepository,
            serverRepository,
            scanJobRepository,
            new DepartmentMapper()
        );
    }

    @Test
    void rejectsUnsupportedDepartmentSortFields() {
        assertThatThrownBy(() -> departmentService.search(
            null, null, 0, 20, "password", "asc"))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessageContaining("Unsupported sort field");
    }

    @Test
    void rejectsRelationshipPageSizesAboveTheDocumentedLimit() {
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(mock(Department.class)));

        assertThatThrownBy(() -> departmentService.getEmployees(
            1L, 0, 101, "lastName", "asc"))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage("Page size must be between 1 and 100");
    }

    @Test
    void blocksDeactivationWhileOperationalDependenciesRemainActive() {
        var department = mock(Department.class);
        when(department.getId()).thenReturn(5L);
        when(department.getDepartmentNumber()).thenReturn("d005");
        when(department.getStatus()).thenReturn(DepartmentStatus.ACTIVE);
        when(department.getVersion()).thenReturn(2L);
        when(departmentRepository.findById(5L)).thenReturn(Optional.of(department));
        when(employeeRepository.countByDepartmentIdAndStatus(5L, EmploymentStatus.ACTIVE))
            .thenReturn(3L);
        when(serverRepository.countByDepartmentIdAndActiveTrue(5L)).thenReturn(2L);
        when(scanJobRepository.countByDepartmentIdAndStatus(5L, ScanJobStatus.RUNNING))
            .thenReturn(1L);

        assertThatThrownBy(() -> departmentService.changeStatus(
            5L, new DepartmentStatusUpdateRequest(DepartmentStatus.INACTIVE, 2L)))
            .isInstanceOf(ResourceConflictException.class)
            .hasMessageContaining("3 active employees, 2 active servers and 1 running scan jobs");
    }
}
