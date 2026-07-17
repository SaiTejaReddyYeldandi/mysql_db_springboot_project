package com.saiteja.operations;

import static org.assertj.core.api.Assertions.assertThat;

import javax.sql.DataSource;

import com.saiteja.operations.department.DepartmentRepository;
import com.saiteja.operations.employee.EmployeeRepository;
import com.saiteja.operations.product.ProductRepository;
import com.saiteja.operations.scanjob.ScanErrorRepository;
import com.saiteja.operations.scanjob.ScanJobRepository;
import com.saiteja.operations.scanjob.ScanJobStatus;
import com.saiteja.operations.scanjob.ScanJobTargetRepository;
import com.saiteja.operations.scanjob.ScanOutcome;
import com.saiteja.operations.scanjob.ScanProgressEventRepository;
import com.saiteja.operations.scanjob.ScanResultRepository;
import com.saiteja.operations.server.ServerEnvironment;
import com.saiteja.operations.server.ServerLifecycleStatus;
import com.saiteja.operations.server.ServerRepository;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("test")
class OperationsPlatformIntegrationTest {

    @Container
    static final MySQLContainer mysql = new MySQLContainer("mysql:8.4")
        .withDatabaseName("operations_test")
        .withUsername("test_user")
        .withPassword("test_password");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @Autowired
    DataSource dataSource;

    @Autowired
    Flyway flyway;

    @Autowired
    DepartmentRepository departmentRepository;

    @Autowired
    EmployeeRepository employeeRepository;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    ServerRepository serverRepository;

    @Autowired
    ScanJobRepository scanJobRepository;

    @Autowired
    ScanJobTargetRepository scanJobTargetRepository;

    @Autowired
    ScanResultRepository scanResultRepository;

    @Autowired
    ScanErrorRepository scanErrorRepository;

    @Autowired
    ScanProgressEventRepository scanProgressEventRepository;

    @Test
    void startsApplicationAndAppliesAllMigrations() {
        var jdbc = JdbcClient.create(dataSource);
        var tables = jdbc.sql("""
            SELECT COUNT(*) FROM information_schema.tables
            WHERE table_schema = DATABASE() AND table_name <> 'flyway_schema_history'
            """).query(Integer.class).single();
        var migrations = flyway.info().applied().length;

        assertThat(tables).isEqualTo(10);
        assertThat(migrations).isEqualTo(6);
        assertThat(departmentRepository.count()).isEqualTo(9);
    }

    @Test
    @Transactional
    void mapsRelationshipsAndQueriesEveryDomainRepository() {
        var jdbc = JdbcClient.create(dataSource);

        jdbc.sql("""
            INSERT INTO application_employees (
                external_employee_number, first_name, last_name, email, hire_date,
                employment_status, department_number, job_title, source_system,
                synchronized_at
            ) VALUES (
                900001, 'Repository', 'Tester', 'repository.tester@example.test',
                '2024-01-15', 'ACTIVE', 'd005', 'Test Engineer', 'integration-test',
                CURRENT_TIMESTAMP(6)
            )
            """).update();

        jdbc.sql("""
            INSERT INTO application_products (
                external_barcode, product_name, brand, primary_category,
                quantity_description, nutrition_grade, unit_price,
                inventory_quantity, product_status, source_system, synchronized_at
            ) VALUES (
                '9900000000001', 'Repository Test Product', 'Test Brand', 'Testing',
                '1 unit', 'a', 19.99, 25, 'ACTIVE', 'integration-test',
                CURRENT_TIMESTAMP(6)
            )
            """).update();

        jdbc.sql("""
            INSERT INTO servers (
                hostname, ip_address, environment, operating_system, region,
                lifecycle_status, active, cpu_cores, memory_gb,
                owner_employee_number, department_number, last_seen_at,
                source_system, source_seed
            ) VALUES
            (
                'repository-test-001', INET6_ATON('10.99.0.1'), 'development',
                'Ubuntu 24.04', 'eu-west', 'online', TRUE, 8, 32, 900001,
                'd005', CURRENT_TIMESTAMP(6), 'integration-test', 'repository-test-v1'
            ),
            (
                'repository-test-002', INET6_ATON('10.99.0.2'), 'test',
                'Ubuntu 24.04', 'eu-west', 'online', TRUE, 8, 32, 900001,
                'd005', CURRENT_TIMESTAMP(6), 'integration-test', 'repository-test-v1'
            ),
            (
                'repository-test-003', INET6_ATON('10.99.0.3'), 'staging',
                'Ubuntu 24.04', 'eu-west', 'online', TRUE, 8, 32, 900001,
                'd005', CURRENT_TIMESTAMP(6), 'integration-test', 'repository-test-v1'
            )
            """).update();

        jdbc.sql("""
            INSERT INTO scan_jobs (
                job_reference, requested_by_employee_number, department_number,
                status, total_targets, completed_targets, successful_targets,
                failed_targets, started_at
            ) VALUES (
                'SCAN-REPOSITORY-TEST', 900001, 'd005', 'RUNNING', 3, 2, 1, 1,
                CURRENT_TIMESTAMP(6)
            )
            """).update();

        var serverOneId = jdbc.sql("SELECT id FROM servers WHERE hostname = 'repository-test-001'")
            .query(Long.class).single();
        var serverTwoId = jdbc.sql("SELECT id FROM servers WHERE hostname = 'repository-test-002'")
            .query(Long.class).single();
        var serverThreeId = jdbc.sql("SELECT id FROM servers WHERE hostname = 'repository-test-003'")
            .query(Long.class).single();
        var jobId = jdbc.sql("SELECT id FROM scan_jobs WHERE job_reference = 'SCAN-REPOSITORY-TEST'")
            .query(Long.class).single();

        jdbc.sql("""
            INSERT INTO scan_job_targets (
                scan_job_id, server_id, target_sequence, status, attempt_count,
                started_at, finished_at
            ) VALUES
                (:jobId, :serverOneId, 1, 'SUCCEEDED', 1, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
                (:jobId, :serverTwoId, 2, 'FAILED', 1, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
                (:jobId, :serverThreeId, 3, 'PENDING', 0, NULL, NULL)
            """)
            .param("jobId", jobId)
            .param("serverOneId", serverOneId)
            .param("serverTwoId", serverTwoId)
            .param("serverThreeId", serverThreeId)
            .update();

        var succeededTargetId = jdbc.sql("""
            SELECT id FROM scan_job_targets
            WHERE scan_job_id = :jobId AND target_sequence = 1
            """).param("jobId", jobId).query(Long.class).single();
        var failedTargetId = jdbc.sql("""
            SELECT id FROM scan_job_targets
            WHERE scan_job_id = :jobId AND target_sequence = 2
            """).param("jobId", jobId).query(Long.class).single();

        jdbc.sql("""
            INSERT INTO scan_results (
                scan_target_id, outcome, risk_score, critical_findings,
                high_findings, medium_findings, low_findings, duration_ms, scanned_at
            ) VALUES (
                :targetId, 'SUCCESS', 12.50, 0, 1, 2, 3, 450,
                CURRENT_TIMESTAMP(6)
            )
            """).param("targetId", succeededTargetId).update();

        jdbc.sql("""
            INSERT INTO scan_errors (
                scan_target_id, error_code, error_message, retryable, occurred_at
            ) VALUES (
                :targetId, 'CONNECTION_TIMEOUT', 'Integration test timeout', TRUE,
                CURRENT_TIMESTAMP(6)
            )
            """).param("targetId", failedTargetId).update();

        jdbc.sql("""
            INSERT INTO scan_progress_events (
                scan_job_id, event_sequence, completed_targets, total_targets,
                status, recorded_at
            ) VALUES (:jobId, 1, 2, 3, 'RUNNING', CURRENT_TIMESTAMP(6))
            """).param("jobId", jobId).update();

        var department = departmentRepository.findByDepartmentNumber("d005").orElseThrow();
        var employee = employeeRepository.findByExternalEmployeeNumber(900001).orElseThrow();
        var product = productRepository.findByExternalBarcode("9900000000001").orElseThrow();
        var server = serverRepository.findByHostnameIgnoreCase("REPOSITORY-TEST-001").orElseThrow();
        var job = scanJobRepository.findByJobReference("SCAN-REPOSITORY-TEST").orElseThrow();

        assertThat(department.getDepartmentName()).isEqualTo("Development");
        assertThat(employee.getDepartment().getDepartmentNumber()).isEqualTo("d005");
        assertThat(product.getProductName()).isEqualTo("Repository Test Product");
        assertThat(server.getEnvironment()).isEqualTo(ServerEnvironment.DEVELOPMENT);
        assertThat(server.getLifecycleStatus()).isEqualTo(ServerLifecycleStatus.ONLINE);
        assertThat(server.getOwner().getExternalEmployeeNumber()).isEqualTo(900001);
        assertThat(job.getStatus()).isEqualTo(ScanJobStatus.RUNNING);
        assertThat(job.getDepartment().getDepartmentNumber()).isEqualTo("d005");
        assertThat(scanJobTargetRepository.countByScanJobId(jobId)).isEqualTo(3);
        assertThat(scanResultRepository.findByScanJobId(jobId, PageRequest.of(0, 10)))
            .singleElement().extracting(result -> result.getOutcome())
            .isEqualTo(ScanOutcome.SUCCESS);
        assertThat(scanErrorRepository.findByScanJobId(jobId, PageRequest.of(0, 10)))
            .singleElement().extracting(error -> error.getErrorCode())
            .isEqualTo("CONNECTION_TIMEOUT");
        assertThat(scanProgressEventRepository.findFirstByScanJobIdOrderByEventSequenceDesc(jobId))
            .hasValueSatisfying(event -> assertThat(event.getCompletedTargets()).isEqualTo(2));
    }
}
