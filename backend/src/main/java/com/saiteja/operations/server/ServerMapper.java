package com.saiteja.operations.server;

import java.net.InetAddress;
import java.net.UnknownHostException;

import org.springframework.stereotype.Component;

@Component
public class ServerMapper {

    public ServerResponse toResponse(Server server) {
        var owner = server.getOwner();
        var department = server.getDepartment();
        return new ServerResponse(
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
            owner.getExternalEmployeeNumber(),
            owner.getFirstName() + " " + owner.getLastName(),
            department.getDepartmentNumber(),
            department.getDepartmentName(),
            server.getLastSeenAt(),
            server.getSourceSystem(),
            server.getVersion(),
            server.getCreatedAt(),
            server.getUpdatedAt()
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
