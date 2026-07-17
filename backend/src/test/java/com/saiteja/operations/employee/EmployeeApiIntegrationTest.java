package com.saiteja.operations.employee;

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
class EmployeeApiIntegrationTest {

    private static final Pattern ID_PATTERN = Pattern.compile("\"id\":(\\d+)");
    private static final Pattern VERSION_PATTERN = Pattern.compile("\"version\":(\\d+)");

    @Container
    static final MySQLContainer mysql = new MySQLContainer("mysql:8.4")
        .withDatabaseName("employee_api_test")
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
        jdbc.sql("DELETE FROM servers").update();
        jdbc.sql("DELETE FROM application_employees").update();
    }

    @Test
    void exposesExactlyTenEmployeeEndpointsAndExecutesTheirCompleteWorkflow() throws Exception {
        var endpointCount = requestMappingHandlerMapping.getHandlerMethods().keySet().stream()
            .filter(mapping -> mapping.getPatternValues().stream()
                .anyMatch(pattern -> pattern.startsWith("/api/v1/employees")))
            .count();
        assertThat(endpointCount).isEqualTo(10);

        var createResponse = request("POST", "/api/v1/employees", """
            {
              "externalEmployeeNumber": 910001,
              "firstName": "API",
              "lastName": "Tester",
              "email": "api.tester@example.test",
              "hireDate": "2025-01-15",
              "departmentNumber": "d005",
              "jobTitle": "Integration Engineer"
            }
            """);
        assertThat(createResponse.statusCode()).isEqualTo(201);
        assertThat(createResponse.headers().firstValue("location"))
            .hasValueSatisfying(location -> assertThat(location).startsWith("/api/v1/employees/"));
        var employeeId = extractLong(ID_PATTERN, createResponse.body());
        var version = extractLong(VERSION_PATTERN, createResponse.body());
        assertThat(version).isZero();

        var getResponse = request("GET", "/api/v1/employees/" + employeeId, null);
        assertThat(getResponse.statusCode()).isEqualTo(200);
        assertThat(getResponse.body()).contains("api.tester@example.test", "Development");

        var listResponse = request("GET",
            "/api/v1/employees?search=API&departmentNumber=d005&status=ACTIVE&sort=lastName", null);
        assertThat(listResponse.statusCode()).isEqualTo(200);
        assertThat(listResponse.body()).contains("\"totalElements\":1", "api.tester@example.test");

        var updateResponse = request("PUT", "/api/v1/employees/" + employeeId, """
            {
              "firstName": "API",
              "lastName": "Engineer",
              "email": "api.engineer@example.test",
              "hireDate": "2025-01-15",
              "jobTitle": "Senior Integration Engineer",
              "version": 0
            }
            """);
        assertThat(updateResponse.statusCode()).isEqualTo(200);
        assertThat(updateResponse.body()).contains("api.engineer@example.test");
        version = extractLong(VERSION_PATTERN, updateResponse.body());
        assertThat(version).isEqualTo(1);

        var statusResponse = request("PATCH", "/api/v1/employees/" + employeeId + "/status", """
            {"status":"INACTIVE","version":1}
            """);
        assertThat(statusResponse.statusCode()).isEqualTo(200);
        assertThat(statusResponse.body()).contains("\"status\":\"INACTIVE\"");
        version = extractLong(VERSION_PATTERN, statusResponse.body());
        assertThat(version).isEqualTo(2);

        var transferResponse = request("PATCH",
            "/api/v1/employees/" + employeeId + "/department", """
            {"departmentNumber":"d007","version":2}
            """);
        assertThat(transferResponse.statusCode()).isEqualTo(200);
        assertThat(transferResponse.body()).contains("\"departmentNumber\":\"d007\"", "Sales");
        version = extractLong(VERSION_PATTERN, transferResponse.body());
        assertThat(version).isEqualTo(3);

        var byNumberResponse = request("GET", "/api/v1/employees/by-number/910001", null);
        assertThat(byNumberResponse.statusCode()).isEqualTo(200);
        assertThat(byNumberResponse.body()).contains("\"id\":" + employeeId);

        JdbcClient.create(dataSource).sql("""
            INSERT INTO servers (
                hostname, ip_address, environment, operating_system, region,
                lifecycle_status, active, cpu_cores, memory_gb,
                owner_employee_number, department_number, last_seen_at,
                source_system, source_seed
            ) VALUES (
                'employee-api-server-001', INET6_ATON('10.91.0.1'), 'test',
                'Ubuntu 24.04', 'eu-west', 'online', TRUE, 8, 32, 910001,
                'd007', CURRENT_TIMESTAMP(6), 'integration-test', 'employee-api-test-v1'
            )
            """).update();

        var serversResponse = request("GET", "/api/v1/employees/" + employeeId + "/servers", null);
        assertThat(serversResponse.statusCode()).isEqualTo(200);
        assertThat(serversResponse.body()).contains("employee-api-server-001", "10.91.0.1");

        var batchResponse = request("POST", "/api/v1/employees/batch/status", """
            {
              "employees":[{"id":%d,"version":3}],
              "status":"ACTIVE"
            }
            """.formatted(employeeId));
        assertThat(batchResponse.statusCode()).isEqualTo(200);
        assertThat(batchResponse.body()).contains("\"updatedCount\":1", "\"status\":\"ACTIVE\"");

        var statisticsResponse = request("GET", "/api/v1/employees/statistics", null);
        assertThat(statisticsResponse.statusCode()).isEqualTo(200);
        assertThat(statisticsResponse.body()).contains(
            "\"totalEmployees\":1", "\"activeEmployees\":1", "\"departmentNumber\":\"d007\"");
    }

    @Test
    void returnsStructuredValidationConflictAndStaleVersionErrors() throws Exception {
        var invalidResponse = request("POST", "/api/v1/employees", """
            {
              "externalEmployeeNumber": 919999,
              "firstName": "",
              "lastName": "Validation",
              "email": "validation.tester@example.test",
              "hireDate": "2025-01-01",
              "departmentNumber": "d005",
              "jobTitle": "Tester"
            }
            """);
        assertThat(invalidResponse.statusCode()).isEqualTo(400);
        assertThat(invalidResponse.body()).contains("Request validation failed", "violations");

        var createResponse = request("POST", "/api/v1/employees", """
            {
              "externalEmployeeNumber": 910002,
              "firstName": "Conflict",
              "lastName": "Tester",
              "email": "conflict.tester@example.test",
              "hireDate": "2025-02-01",
              "departmentNumber": "d005"
            }
            """);
        assertThat(createResponse.statusCode()).isEqualTo(201);
        var employeeId = extractLong(ID_PATTERN, createResponse.body());

        var duplicateResponse = request("POST", "/api/v1/employees", """
            {
              "externalEmployeeNumber": 910002,
              "firstName": "Duplicate",
              "lastName": "Tester",
              "email": "another.tester@example.test",
              "hireDate": "2025-02-01",
              "departmentNumber": "d005"
            }
            """);
        assertThat(duplicateResponse.statusCode()).isEqualTo(409);
        assertThat(duplicateResponse.body()).contains("already exists");

        var firstUpdate = request("PATCH", "/api/v1/employees/" + employeeId + "/status", """
            {"status":"INACTIVE","version":0}
            """);
        assertThat(firstUpdate.statusCode()).isEqualTo(200);

        var staleUpdate = request("PATCH", "/api/v1/employees/" + employeeId + "/status", """
            {"status":"ACTIVE","version":0}
            """);
        assertThat(staleUpdate.statusCode()).isEqualTo(409);
        assertThat(staleUpdate.body()).contains("request supplied version 0");
    }

    private HttpResponse<String> request(String method, String path, String body) throws Exception {
        var builder = HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:" + port + path))
            .header("Accept", "application/json")
            .header("X-Correlation-ID", "employee-api-integration-test");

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
