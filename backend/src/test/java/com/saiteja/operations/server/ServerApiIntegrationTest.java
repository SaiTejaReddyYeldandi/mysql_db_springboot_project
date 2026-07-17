package com.saiteja.operations.server;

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
class ServerApiIntegrationTest {

    private static final Pattern ID_PATTERN = Pattern.compile("\"id\":(\\d+)");
    private static final Pattern VERSION_PATTERN = Pattern.compile("\"version\":(\\d+)");

    @Container
    static final MySQLContainer mysql = new MySQLContainer("mysql:8.4")
        .withDatabaseName("server_api_test")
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
    void prepareEmployeesAndClearMutableData() {
        var jdbc = JdbcClient.create(dataSource);
        jdbc.sql("DELETE FROM scan_progress_events").update();
        jdbc.sql("DELETE FROM scan_errors").update();
        jdbc.sql("DELETE FROM scan_results").update();
        jdbc.sql("DELETE FROM scan_job_targets").update();
        jdbc.sql("DELETE FROM scan_jobs").update();
        jdbc.sql("DELETE FROM servers").update();
        jdbc.sql("DELETE FROM application_employees").update();
        jdbc.sql("""
            INSERT INTO application_employees (
                external_employee_number, first_name, last_name, email, hire_date,
                employment_status, department_number, job_title, source_system,
                source_updated_at, synchronized_at
            ) VALUES
                (930001, 'Server', 'Owner', 'server.owner@example.test', '2024-01-01',
                 'ACTIVE', 'd005', 'Infrastructure Engineer', 'integration-test',
                 CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
                (930002, 'Platform', 'Owner', 'platform.owner@example.test', '2024-02-01',
                 'ACTIVE', 'd007', 'Platform Engineer', 'integration-test',
                 CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6))
            """).update();
    }

    @Test
    void exposesExactlyTenServerEndpointsAndExecutesTheirCompleteWorkflow() throws Exception {
        var endpointCount = requestMappingHandlerMapping.getHandlerMethods().keySet().stream()
            .filter(mapping -> mapping.getPatternValues().stream()
                .anyMatch(pattern -> pattern.startsWith("/api/v1/servers")))
            .count();
        assertThat(endpointCount).isEqualTo(10);

        var createResponse = request("POST", "/api/v1/servers", """
            {
              "hostname":"server-api-001",
              "ipAddress":"10.93.0.1",
              "environment":"TEST",
              "operatingSystem":"Ubuntu 24.04",
              "region":"eu-west",
              "cpuCores":8,
              "memoryGb":32,
              "ownerEmployeeNumber":930001,
              "departmentNumber":"d005"
            }
            """);
        assertThat(createResponse.statusCode()).isEqualTo(201);
        assertThat(createResponse.headers().firstValue("location"))
            .hasValueSatisfying(location -> assertThat(location).startsWith("/api/v1/servers/"));
        var serverId = extractLong(ID_PATTERN, createResponse.body());
        assertThat(extractLong(VERSION_PATTERN, createResponse.body())).isZero();
        assertThat(createResponse.body()).contains(
            "\"lifecycleStatus\":\"PROVISIONING\"", "\"active\":true", "10.93.0.1");

        var getResponse = request("GET", "/api/v1/servers/" + serverId, null);
        assertThat(getResponse.statusCode()).isEqualTo(200);
        assertThat(getResponse.body()).contains("server-api-001", "Server Owner", "Development");

        var listResponse = request("GET", "/api/v1/servers?search=server-api"
            + "&environment=TEST&region=eu-west&lifecycleStatus=PROVISIONING&active=true"
            + "&ownerEmployeeNumber=930001&departmentNumber=d005&sort=hostname", null);
        assertThat(listResponse.statusCode()).isEqualTo(200);
        assertThat(listResponse.body()).contains("\"totalElements\":1", "server-api-001");

        var updateResponse = request("PUT", "/api/v1/servers/" + serverId, """
            {
              "hostname":"server-api-updated",
              "ipAddress":"10.93.0.2",
              "environment":"STAGING",
              "operatingSystem":"Red Hat Enterprise Linux 9",
              "region":"us-east",
              "cpuCores":16,
              "memoryGb":64,
              "ownerEmployeeNumber":930002,
              "departmentNumber":"d007",
              "version":0
            }
            """);
        assertThat(updateResponse.statusCode()).isEqualTo(200);
        assertThat(updateResponse.body()).contains(
            "server-api-updated", "10.93.0.2", "\"version\":1", "\"departmentNumber\":\"d007\"");

        var activationResponse = request("PATCH",
            "/api/v1/servers/" + serverId + "/activation", """
            {"active":false,"version":1}
            """);
        assertThat(activationResponse.statusCode()).isEqualTo(200);
        assertThat(activationResponse.body()).contains("\"active\":false", "\"version\":2");

        var lifecycleResponse = request("PATCH",
            "/api/v1/servers/" + serverId + "/lifecycle", """
            {"lifecycleStatus":"ONLINE","version":2}
            """);
        assertThat(lifecycleResponse.statusCode()).isEqualTo(200);
        assertThat(lifecycleResponse.body()).contains("\"lifecycleStatus\":\"ONLINE\"", "\"version\":3");

        var ownerResponse = request("GET", "/api/v1/servers/by-owner/930002", null);
        assertThat(ownerResponse.statusCode()).isEqualTo(200);
        assertThat(ownerResponse.body()).contains("\"totalElements\":1", "server-api-updated");

        var batchResponse = request("POST", "/api/v1/servers/batch/lifecycle", """
            {"servers":[{"id":%d,"version":3}],"lifecycleStatus":"MAINTENANCE"}
            """.formatted(serverId));
        assertThat(batchResponse.statusCode()).isEqualTo(200);
        assertThat(batchResponse.body()).contains(
            "\"updatedCount\":1", "\"lifecycleStatus\":\"MAINTENANCE\"");

        var statisticsResponse = request("GET", "/api/v1/servers/statistics", null);
        assertThat(statisticsResponse.statusCode()).isEqualTo(200);
        assertThat(statisticsResponse.body()).contains(
            "\"totalServers\":1", "\"activeServers\":0", "\"inactiveServers\":1",
            "\"environment\":\"STAGING\"", "\"lifecycleStatus\":\"MAINTENANCE\"",
            "\"region\":\"us-east\"");

        var deleteResponse = request("DELETE", "/api/v1/servers/" + serverId + "?version=4", null);
        assertThat(deleteResponse.statusCode()).isEqualTo(204);
        assertThat(request("GET", "/api/v1/servers/" + serverId, null).statusCode()).isEqualTo(404);
    }

    @Test
    void returnsStructuredValidationConflictTransitionStaleAndScanHistoryErrors() throws Exception {
        var invalidResponse = request("POST", "/api/v1/servers", """
            {
              "hostname":"-",
              "ipAddress":"not-an-ip",
              "environment":"TEST",
              "operatingSystem":"",
              "region":"eu-west",
              "cpuCores":3,
              "memoryGb":12,
              "ownerEmployeeNumber":930001,
              "departmentNumber":"d005"
            }
            """);
        assertThat(invalidResponse.statusCode()).isEqualTo(400);
        assertThat(invalidResponse.body()).contains("Request validation failed", "violations");

        var createResponse = request("POST", "/api/v1/servers", """
            {
              "hostname":"server-api-blocked",
              "ipAddress":"10.93.1.1",
              "environment":"TEST",
              "operatingSystem":"Ubuntu 24.04",
              "region":"eu-west",
              "cpuCores":8,
              "memoryGb":32,
              "ownerEmployeeNumber":930001,
              "departmentNumber":"d005"
            }
            """);
        assertThat(createResponse.statusCode()).isEqualTo(201);
        var serverId = extractLong(ID_PATTERN, createResponse.body());

        var duplicateResponse = request("POST", "/api/v1/servers", """
            {
              "hostname":"server-api-blocked",
              "ipAddress":"10.93.1.2",
              "environment":"TEST",
              "operatingSystem":"Ubuntu 24.04",
              "region":"eu-west",
              "cpuCores":8,
              "memoryGb":32,
              "ownerEmployeeNumber":930001,
              "departmentNumber":"d005"
            }
            """);
        assertThat(duplicateResponse.statusCode()).isEqualTo(409);
        assertThat(duplicateResponse.body()).contains("hostname server-api-blocked already exists");

        var staleResponse = request("PATCH",
            "/api/v1/servers/" + serverId + "/activation", """
            {"active":false,"version":9}
            """);
        assertThat(staleResponse.statusCode()).isEqualTo(409);
        assertThat(staleResponse.body()).contains("request supplied version 9");

        var invalidTransitionResponse = request("PATCH",
            "/api/v1/servers/" + serverId + "/lifecycle", """
            {"lifecycleStatus":"MAINTENANCE","version":0}
            """);
        assertThat(invalidTransitionResponse.statusCode()).isEqualTo(409);
        assertThat(invalidTransitionResponse.body()).contains("transition from PROVISIONING to MAINTENANCE is not allowed");

        insertScanHistory(serverId);
        var blockedDeleteResponse = request("DELETE",
            "/api/v1/servers/" + serverId + "?version=0", null);
        assertThat(blockedDeleteResponse.statusCode()).isEqualTo(409);
        assertThat(blockedDeleteResponse.body()).contains("scan target records reference it");
    }

    private void insertScanHistory(long serverId) {
        var jdbc = JdbcClient.create(dataSource);
        jdbc.sql("""
            INSERT INTO scan_jobs (
                job_reference, requested_by_employee_number, department_number, status,
                total_targets, completed_targets, successful_targets, failed_targets,
                started_at, finished_at
            ) VALUES (
                'SERVER-API-JOB-001', 930001, 'd005', 'COMPLETED',
                1, 1, 1, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)
            )
            """).update();
        var jobId = jdbc.sql("SELECT id FROM scan_jobs WHERE job_reference = 'SERVER-API-JOB-001'")
            .query(Long.class).single();
        jdbc.sql("""
            INSERT INTO scan_job_targets (
                scan_job_id, server_id, target_sequence, status, attempt_count,
                started_at, finished_at
            ) VALUES (?, ?, 1, 'SUCCEEDED', 1, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6))
            """).params(jobId, serverId).update();
    }

    private HttpResponse<String> request(String method, String path, String body) throws Exception {
        var builder = HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:" + port + path))
            .header("Accept", "application/json")
            .header("X-Correlation-ID", "server-api-integration-test");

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
