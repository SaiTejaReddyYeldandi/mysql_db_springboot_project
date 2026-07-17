package com.saiteja.operations.department;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class DepartmentApiIntegrationTest {

    private static final Pattern ID_PATTERN = Pattern.compile("\"id\":(\\d+)");
    private static final Pattern VERSION_PATTERN = Pattern.compile("\"version\":(\\d+)");

    @Container
    static final MySQLContainer mysql = new MySQLContainer("mysql:8.4")
        .withDatabaseName("department_api_test")
        .withUsername("test_user")
        .withPassword("test_password");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @LocalServerPort
    int port;

    @Autowired
    DataSource dataSource;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    RequestMappingHandlerMapping requestMappingHandlerMapping;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @BeforeEach
    void clearMutableTestData() {
        var jdbc = JdbcClient.create(dataSource);
        jdbc.sql("DELETE FROM scan_progress_events").update();
        jdbc.sql("DELETE FROM scan_errors").update();
        jdbc.sql("DELETE FROM scan_results").update();
        jdbc.sql("DELETE FROM scan_job_targets").update();
        jdbc.sql("DELETE FROM scan_jobs").update();
        jdbc.sql("DELETE FROM servers").update();
        jdbc.sql("DELETE FROM application_employees").update();
        jdbc.sql("DELETE FROM application_departments WHERE department_number NOT BETWEEN 'd001' AND 'd009'")
            .update();
    }

    @Test
    void exposesExactlyEightDepartmentEndpointsAndExecutesTheirCompleteWorkflow() throws Exception {
        var endpointCount = requestMappingHandlerMapping.getHandlerMethods().keySet().stream()
            .filter(mapping -> mapping.getPatternValues().stream()
                .anyMatch(pattern -> pattern.startsWith("/api/v1/departments")))
            .count();
        assertThat(endpointCount).isEqualTo(8);

        var createResponse = request("POST", "/api/v1/departments", """
            {"departmentNumber":"d010","departmentName":"Platform Engineering"}
            """);
        assertThat(createResponse.statusCode()).isEqualTo(201);
        assertThat(createResponse.headers().firstValue("location"))
            .hasValueSatisfying(location -> assertThat(location).startsWith("/api/v1/departments/"));
        var departmentId = extractLong(ID_PATTERN, createResponse.body());
        assertThat(extractLong(VERSION_PATTERN, createResponse.body())).isZero();

        var getResponse = request("GET", "/api/v1/departments/" + departmentId, null);
        assertThat(getResponse.statusCode()).isEqualTo(200);
        assertThat(getResponse.body()).contains("d010", "Platform Engineering", "ACTIVE");

        var listResponse = request("GET",
            "/api/v1/departments?search=Platform&status=ACTIVE&sort=departmentName", null);
        assertThat(listResponse.statusCode()).isEqualTo(200);
        assertThat(listResponse.body()).contains("\"totalElements\":1", "Platform Engineering");

        var updateResponse = request("PUT", "/api/v1/departments/" + departmentId, """
            {"departmentName":"Platform Operations","version":0}
            """);
        assertThat(updateResponse.statusCode()).isEqualTo(200);
        assertThat(updateResponse.body()).contains("Platform Operations");
        assertThat(extractLong(VERSION_PATTERN, updateResponse.body())).isEqualTo(1);

        insertOperationalRelationships();

        var employeesResponse = request("GET",
            "/api/v1/departments/" + departmentId + "/employees", null);
        assertThat(employeesResponse.statusCode()).isEqualTo(200);
        assertThat(employeesResponse.body()).contains("department.employee@example.test", "\"totalElements\":1");

        var serversResponse = request("GET",
            "/api/v1/departments/" + departmentId + "/servers", null);
        assertThat(serversResponse.statusCode()).isEqualTo(200);
        assertThat(serversResponse.body()).contains("department-api-server-001", "10.92.0.1");

        var summaryResponse = request("GET",
            "/api/v1/departments/" + departmentId + "/summary", null);
        assertThat(summaryResponse.statusCode()).isEqualTo(200);
        assertThat(summaryResponse.body()).contains(
            "\"totalEmployees\":1", "\"activeEmployees\":1",
            "\"totalServers\":1", "\"activeServers\":1",
            "\"totalScanJobs\":1", "\"runningScanJobs\":1");

        var blockedStatusResponse = request("PATCH",
            "/api/v1/departments/" + departmentId + "/status", """
            {"status":"INACTIVE","version":1}
            """);
        assertThat(blockedStatusResponse.statusCode()).isEqualTo(409);
        assertThat(blockedStatusResponse.body()).contains("cannot be deactivated", "active employees");

        var emptyCreateResponse = request("POST", "/api/v1/departments", """
            {"departmentNumber":"d011","departmentName":"Archive Department"}
            """);
        var emptyDepartmentId = extractLong(ID_PATTERN, emptyCreateResponse.body());
        var statusResponse = request("PATCH",
            "/api/v1/departments/" + emptyDepartmentId + "/status", """
            {"status":"INACTIVE","version":0}
            """);
        assertThat(statusResponse.statusCode()).isEqualTo(200);
        assertThat(statusResponse.body()).contains("\"status\":\"INACTIVE\"", "\"version\":1");
    }

    @Test
    void returnsStructuredValidationConflictAndStaleVersionErrors() throws Exception {
        var invalidResponse = request("POST", "/api/v1/departments", """
            {"departmentNumber":"D12","departmentName":""}
            """);
        assertThat(invalidResponse.statusCode()).isEqualTo(400);
        assertThat(invalidResponse.body()).contains("Request validation failed", "violations");

        var createResponse = request("POST", "/api/v1/departments", """
            {"departmentNumber":"d012","departmentName":"API Reliability"}
            """);
        assertThat(createResponse.statusCode()).isEqualTo(201);
        var departmentId = extractLong(ID_PATTERN, createResponse.body());

        var duplicateNumberResponse = request("POST", "/api/v1/departments", """
            {"departmentNumber":"d012","departmentName":"Another Name"}
            """);
        assertThat(duplicateNumberResponse.statusCode()).isEqualTo(409);
        assertThat(duplicateNumberResponse.body()).contains("Department number d012 already exists");

        var duplicateNameResponse = request("POST", "/api/v1/departments", """
            {"departmentNumber":"d013","departmentName":"API Reliability"}
            """);
        assertThat(duplicateNameResponse.statusCode()).isEqualTo(409);
        assertThat(duplicateNameResponse.body()).contains("Department name API Reliability already exists");

        var staleUpdateResponse = request("PUT", "/api/v1/departments/" + departmentId, """
            {"departmentName":"Stale Update","version":9}
            """);
        assertThat(staleUpdateResponse.statusCode()).isEqualTo(409);
        assertThat(staleUpdateResponse.body()).contains("request supplied version 9");
    }

    private void insertOperationalRelationships() {
        var jdbc = JdbcClient.create(dataSource);
        jdbc.sql("""
            INSERT INTO application_employees (
                external_employee_number, first_name, last_name, email, hire_date,
                employment_status, department_number, job_title, source_system,
                source_updated_at, synchronized_at
            ) VALUES (
                920001, 'Department', 'Employee', 'department.employee@example.test',
                '2025-03-01', 'ACTIVE', 'd010', 'Platform Engineer', 'integration-test',
                CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)
            )
            """).update();
        jdbc.sql("""
            INSERT INTO servers (
                hostname, ip_address, environment, operating_system, region,
                lifecycle_status, active, cpu_cores, memory_gb,
                owner_employee_number, department_number, last_seen_at,
                source_system, source_seed
            ) VALUES (
                'department-api-server-001', INET6_ATON('10.92.0.1'), 'test',
                'Ubuntu 24.04', 'eu-west', 'online', TRUE, 8, 32, 920001,
                'd010', CURRENT_TIMESTAMP(6), 'integration-test', 'department-api-test-v1'
            )
            """).update();
        jdbc.sql("""
            INSERT INTO scan_jobs (
                job_reference, requested_by_employee_number, department_number, status,
                total_targets, completed_targets, successful_targets, failed_targets,
                started_at
            ) VALUES (
                'DEPT-API-JOB-001', 920001, 'd010', 'RUNNING',
                1, 0, 0, 0, CURRENT_TIMESTAMP(6)
            )
            """).update();
    }

    private HttpResponse<String> request(String method, String path, String body) throws Exception {
        var builder = HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:" + port + path))
            .header("Accept", "application/json")
            .header("X-Correlation-ID", "department-api-integration-test");

        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }
        else {
            builder.header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        }
        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private long extractLong(Pattern pattern, String body) {
        var matcher = pattern.matcher(body);
        assertThat(matcher.find()).as("response contains %s", pattern).isTrue();
        return Long.parseLong(matcher.group(1));
    }
}
