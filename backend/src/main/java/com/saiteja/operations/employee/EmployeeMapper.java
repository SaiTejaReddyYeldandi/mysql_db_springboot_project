package com.saiteja.operations.employee;

import java.net.InetAddress;
import java.net.UnknownHostException;

import com.saiteja.operations.server.Server;

import org.springframework.stereotype.Component;

@Component
public class EmployeeMapper {

    public EmployeeResponse toResponse(Employee employee) {
        var department = employee.getDepartment();
        return new EmployeeResponse(
            employee.getId(),
            employee.getExternalEmployeeNumber(),
            employee.getFirstName(),
            employee.getLastName(),
            employee.getEmail(),
            employee.getHireDate(),
            employee.getStatus(),
            department == null ? null : department.getDepartmentNumber(),
            department == null ? null : department.getDepartmentName(),
            employee.getJobTitle(),
            employee.getSourceSystem(),
            employee.getSynchronizedAt(),
            employee.getVersion(),
            employee.getCreatedAt(),
            employee.getUpdatedAt()
        );
    }

    public EmployeeServerResponse toServerResponse(Server server) {
        return new EmployeeServerResponse(
            server.getId(),
            server.getHostname(),
            formatIpAddress(server.getIpAddress()),
            server.getEnvironment(),
            server.getOperatingSystem(),
            server.getRegion(),
            server.getLifecycleStatus(),
            server.isActive(),
            server.getCpuCores(),
            server.getMemoryGb(),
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
