package com.saiteja.operations.department;

import java.net.InetAddress;
import java.net.UnknownHostException;

import com.saiteja.operations.employee.Employee;
import com.saiteja.operations.server.Server;

import org.springframework.stereotype.Component;

@Component
public class DepartmentMapper {

    public DepartmentResponse toResponse(Department department) {
        return new DepartmentResponse(
            department.getId(),
            department.getDepartmentNumber(),
            department.getDepartmentName(),
            department.getStatus(),
            department.getVersion(),
            department.getCreatedAt(),
            department.getUpdatedAt()
        );
    }

    public DepartmentEmployeeResponse toEmployeeResponse(Employee employee) {
        return new DepartmentEmployeeResponse(
            employee.getId(),
            employee.getExternalEmployeeNumber(),
            employee.getFirstName(),
            employee.getLastName(),
            employee.getEmail(),
            employee.getHireDate(),
            employee.getStatus(),
            employee.getJobTitle(),
            employee.getVersion()
        );
    }

    public DepartmentServerResponse toServerResponse(Server server) {
        return new DepartmentServerResponse(
            server.getId(),
            server.getHostname(),
            formatIpAddress(server.getIpAddress()),
            server.getEnvironment(),
            server.getOperatingSystem(),
            server.getRegion(),
            server.getLifecycleStatus(),
            server.isActive(),
            server.getOwner().getExternalEmployeeNumber(),
            server.getLastSeenAt(),
            server.getVersion()
        );
    }

    private String formatIpAddress(byte[] address) {
        try {
            return address == null ? null : InetAddress.getByAddress(address).getHostAddress();
        }
        catch (UnknownHostException exception) {
            throw new IllegalStateException("Database contains an invalid binary IP address", exception);
        }
    }
}
