package com.saiteja.operations.server;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface ServerRepository
        extends JpaRepository<Server, Long>, JpaSpecificationExecutor<Server> {

    Optional<Server> findByHostnameIgnoreCase(String hostname);

    boolean existsByHostnameIgnoreCase(String hostname);

    boolean existsByHostnameIgnoreCaseAndIdNot(String hostname, Long id);

    boolean existsByIpAddress(byte[] ipAddress);

    boolean existsByIpAddressAndIdNot(byte[] ipAddress, Long id);

    long countByOwnerExternalEmployeeNumber(Integer externalEmployeeNumber);

    Page<Server> findByOwnerId(Long employeeId, Pageable pageable);

    Page<Server> findByOwnerExternalEmployeeNumber(
        Integer externalEmployeeNumber, Pageable pageable);

    Page<Server> findByDepartmentId(Long departmentId, Pageable pageable);

    long countByDepartmentId(Long departmentId);

    long countByDepartmentIdAndActiveTrue(Long departmentId);

    long countByActiveTrue();

    @Query("""
        select server.environment as environment, count(server.id) as serverCount
        from Server server
        group by server.environment
        order by server.environment
        """)
    java.util.List<EnvironmentCountView> countByEnvironment();

    @Query("""
        select server.lifecycleStatus as lifecycleStatus, count(server.id) as serverCount
        from Server server
        group by server.lifecycleStatus
        order by server.lifecycleStatus
        """)
    java.util.List<LifecycleCountView> countByLifecycleStatus();

    @Query("""
        select server.region as region, count(server.id) as serverCount
        from Server server
        group by server.region
        order by server.region
        """)
    java.util.List<RegionCountView> countByRegion();

    interface EnvironmentCountView {
        ServerEnvironment getEnvironment();

        long getServerCount();
    }

    interface LifecycleCountView {
        ServerLifecycleStatus getLifecycleStatus();

        long getServerCount();
    }

    interface RegionCountView {
        String getRegion();

        long getServerCount();
    }
}
