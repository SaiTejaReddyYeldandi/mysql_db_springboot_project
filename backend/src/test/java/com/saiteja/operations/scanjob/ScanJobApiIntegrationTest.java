package com.saiteja.operations.scanjob;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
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
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "app.scan.simulated-delay-ms=250"
)
@ActiveProfiles("test")
class ScanJobApiIntegrationTest {

    private static final Pattern ID_PATTERN = Pattern.compile("\"id\":(\\d+)");

    @Container
    static final MySQLContainer mysql = new MySQLContainer("mysql:8.4")
        .withDatabaseName("scan_job_api_test")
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
    void prepareScanInventory() {
        var jdbc = JdbcClient.create(dataSource);
        jdbc.sql("DELETE FROM scan_progress_events").update();
        jdbc.sql("DELETE FROM scan_errors").update();
        jdbc.sql("DELETE FROM scan_results").update();
        jdbc.sql("DELETE FROM scan_job_targets").update();
        jdbc.sql("UPDATE scan_jobs SET retry_of_job_id = NULL").update();
        jdbc.sql("DELETE FROM scan_jobs").update();
        jdbc.sql("DELETE FROM servers").update();
        jdbc.sql("DELETE FROM application_employees").update();
        jdbc.sql("""
            INSERT INTO application_employees (
                external_employee_number, first_name, last_name, email, hire_date,
                employment_status, department_number, job_title, source_system,
                source_updated_at, synchronized_at
            ) VALUES (
                940001, 'Scan', 'Operator', 'scan.operator@example.test', '2024-01-01',
                'ACTIVE', 'd005', 'Security Engineer', 'integration-test',
                CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)
            )
            """).update();

        for (var index = 1; index <= 10; index++) {
            jdbc.sql("""
                INSERT INTO servers (
                    hostname, ip_address, environment, operating_system, region,
                    lifecycle_status, active, cpu_cores, memory_gb,
                    owner_employee_number, department_number, last_seen_at,
                    source_system, source_seed
                ) VALUES (?, INET6_ATON(?), 'test', 'Ubuntu 24.04', 'eu-west',
                    'online', TRUE, 8, 32, 940001, 'd005', CURRENT_TIMESTAMP(6),
                    'integration-test', ?)
                """).params(
                    "scan-api-server-%03d".formatted(index),
                    "10.95.0." + index,
                    "scan-api-test-" + index
                ).update();
        }
    }

    @Test
    void exposesExactlyTwelveEndpointsAndExecutesAsyncRetryCancelAndReadWorkflows() throws Exception {
        var endpointCount = requestMappingHandlerMapping.getHandlerMethods().keySet().stream()
            .filter(mapping -> mapping.getPatternValues().stream()
                .anyMatch(pattern -> pattern.startsWith("/api/v1/scan-jobs")))
            .count();
        assertThat(endpointCount).isEqualTo(12);

        var serverIds = serverIds();
        var createResponse = createJob(serverIds);
        assertThat(createResponse.statusCode()).isEqualTo(202);
        assertThat(createResponse.headers().firstValue("location"))
            .hasValueSatisfying(location -> assertThat(location).startsWith("/api/v1/scan-jobs/"));
        var jobId = extractLong(ID_PATTERN, createResponse.body());

        var terminalProgress = waitForTerminal(jobId);
        assertThat(terminalProgress.body()).contains(
            "\"status\":\"PARTIAL\"", "\"totalTargets\":10",
            "\"completedTargets\":10", "\"successfulTargets\":9",
            "\"failedTargets\":1", "\"progressPercentage\":100.00");

        var getResponse = request("GET", "/api/v1/scan-jobs/" + jobId, null);
        assertThat(getResponse.statusCode()).isEqualTo(200);
        assertThat(getResponse.body()).contains("\"id\":" + jobId, "Scan Operator", "Development");

        var listResponse = request("GET", "/api/v1/scan-jobs?search=SCAN&status=PARTIAL"
            + "&departmentNumber=d005&requestedByEmployeeNumber=940001&retry=false", null);
        assertThat(listResponse.statusCode()).isEqualTo(200);
        assertThat(listResponse.body()).contains("\"totalElements\":1");

        var targetsResponse = request("GET", "/api/v1/scan-jobs/" + jobId + "/targets", null);
        assertThat(targetsResponse.statusCode()).isEqualTo(200);
        assertThat(targetsResponse.body()).contains("\"totalElements\":10", "scan-api-server-001");

        var resultsResponse = request("GET", "/api/v1/scan-jobs/" + jobId + "/results", null);
        assertThat(resultsResponse.statusCode()).isEqualTo(200);
        assertThat(resultsResponse.body()).contains("\"totalElements\":10", "\"outcome\":\"FAILED\"");

        var errorsResponse = request("GET", "/api/v1/scan-jobs/" + jobId + "/errors", null);
        assertThat(errorsResponse.statusCode()).isEqualTo(200);
        assertThat(errorsResponse.body()).contains(
            "\"totalElements\":1", "DEMO_CONNECTION_TIMEOUT", "\"retryable\":true");

        var eventsResponse = request("GET",
            "/api/v1/scan-jobs/" + jobId + "/progress-events", null);
        assertThat(eventsResponse.statusCode()).isEqualTo(200);
        assertThat(eventsResponse.body()).contains("\"totalElements\":2", "\"eventSequence\":1");

        var retryResponse = request("POST", "/api/v1/scan-jobs/" + jobId + "/retry", null);
        assertThat(retryResponse.statusCode()).isEqualTo(202);
        var retryJobId = extractLong(ID_PATTERN, retryResponse.body());
        var retryProgress = waitForTerminal(retryJobId);
        assertThat(retryProgress.body()).contains(
            "\"status\":\"FAILED\"", "\"totalTargets\":1", "\"failedTargets\":1");
        assertThat(request("GET", "/api/v1/scan-jobs/" + retryJobId, null).body())
            .contains("\"retryOfJobId\":" + jobId);

        var cancellableJobId = extractLong(ID_PATTERN, createJob(serverIds).body());
        var cancelResponse = request("POST", "/api/v1/scan-jobs/" + cancellableJobId + "/cancel", null);
        assertThat(cancelResponse.statusCode()).isEqualTo(200);
        assertThat(cancelResponse.body()).contains("\"status\":\"CANCELLED\"", "\"terminal\":true");

        var batchJobOne = extractLong(ID_PATTERN, createJob(serverIds).body());
        var batchJobTwo = extractLong(ID_PATTERN, createJob(serverIds).body());
        var batchCancelResponse = request("POST", "/api/v1/scan-jobs/batch/cancel", """
            {"jobIds":[%d,%d]}
            """.formatted(batchJobOne, batchJobTwo));
        assertThat(batchCancelResponse.statusCode()).isEqualTo(200);
        assertThat(batchCancelResponse.body()).contains("\"cancelledCount\":2");

        var statisticsResponse = request("GET", "/api/v1/scan-jobs/statistics", null);
        assertThat(statisticsResponse.statusCode()).isEqualTo(200);
        assertThat(statisticsResponse.body()).contains(
            "\"totalJobs\":5", "\"totalTargets\":41",
            "\"successfulTargets\":9", "\"failedTargets\":2");

        Thread.sleep(700);
    }

    @Test
    void rejectsInvalidDuplicateMisalignedAndIllegalStateRequests() throws Exception {
        var serverIds = serverIds();
        var invalidResponse = request("POST", "/api/v1/scan-jobs", """
            {"requestedByEmployeeNumber":940001,"departmentNumber":"bad","serverIds":[]}
            """);
        assertThat(invalidResponse.statusCode()).isEqualTo(400);
        assertThat(invalidResponse.body()).contains("Request validation failed", "violations");

        var duplicateResponse = request("POST", "/api/v1/scan-jobs", """
            {"requestedByEmployeeNumber":940001,"departmentNumber":"d005","serverIds":[%d,%d]}
            """.formatted(serverIds.get(0), serverIds.get(0)));
        assertThat(duplicateResponse.statusCode()).isEqualTo(400);
        assertThat(duplicateResponse.body()).contains("duplicate server ID");

        var misalignedResponse = request("POST", "/api/v1/scan-jobs", """
            {"requestedByEmployeeNumber":940001,"departmentNumber":"d007","serverIds":[%d]}
            """.formatted(serverIds.get(0)));
        assertThat(misalignedResponse.statusCode()).isEqualTo(409);
        assertThat(misalignedResponse.body()).contains("not assigned to department d007");

        assertThat(request("GET", "/api/v1/scan-jobs/999999", null).statusCode()).isEqualTo(404);

        var runningJobId = extractLong(ID_PATTERN, createJob(serverIds).body());
        var illegalRetry = request("POST", "/api/v1/scan-jobs/" + runningJobId + "/retry", null);
        assertThat(illegalRetry.statusCode()).isEqualTo(409);
        assertThat(illegalRetry.body()).contains("cannot be retried");
        request("POST", "/api/v1/scan-jobs/" + runningJobId + "/cancel", null);
        Thread.sleep(700);
    }

    private HttpResponse<String> createJob(List<Long> serverIds) throws Exception {
        var ids = String.join(",", serverIds.stream().map(String::valueOf).toList());
        return request("POST", "/api/v1/scan-jobs", """
            {"requestedByEmployeeNumber":940001,"departmentNumber":"d005","serverIds":[%s]}
            """.formatted(ids));
    }

    private List<Long> serverIds() {
        return JdbcClient.create(dataSource)
            .sql("SELECT id FROM servers ORDER BY id")
            .query(Long.class)
            .list();
    }

    private HttpResponse<String> waitForTerminal(long jobId) throws Exception {
        HttpResponse<String> response = null;
        for (var attempt = 0; attempt < 120; attempt++) {
            response = request("GET", "/api/v1/scan-jobs/" + jobId + "/progress", null);
            if (response.body().contains("\"terminal\":true")) {
                return response;
            }
            Thread.sleep(50);
        }
        assertThat(response).as("last progress response").isNotNull();
        throw new AssertionError("Scan job did not reach a terminal state: " + response.body());
    }

    private HttpResponse<String> request(String method, String path, String body) throws Exception {
        var builder = HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:" + port + path))
            .header("Accept", "application/json")
            .header("X-Correlation-ID", "scan-job-api-integration-test");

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
        assertThat(matcher.find()).as("response contains %s: %s", pattern, body).isTrue();
        return Long.parseLong(matcher.group(1));
    }
}
