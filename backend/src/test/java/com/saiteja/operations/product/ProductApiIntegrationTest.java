package com.saiteja.operations.product;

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
class ProductApiIntegrationTest {

    private static final Pattern ID_PATTERN = Pattern.compile("\"id\":(\\d+)");
    private static final Pattern VERSION_PATTERN = Pattern.compile("\"version\":(\\d+)");

    @Container
    static final MySQLContainer mysql = new MySQLContainer("mysql:8.4")
        .withDatabaseName("product_api_test")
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
        JdbcClient.create(dataSource).sql("DELETE FROM application_products").update();
    }

    @Test
    void exposesExactlyTenProductEndpointsAndExecutesTheirCompleteWorkflow() throws Exception {
        var endpointCount = requestMappingHandlerMapping.getHandlerMethods().keySet().stream()
            .filter(mapping -> mapping.getPatternValues().stream()
                .anyMatch(pattern -> pattern.startsWith("/api/v1/products")))
            .count();
        assertThat(endpointCount).isEqualTo(10);

        var createResponse = request("POST", "/api/v1/products", """
            {
              "externalBarcode":"9000000000001",
              "productName":"Portfolio Protein Bar",
              "brand":"Codex Foods",
              "primaryCategory":"Demo Snacks",
              "quantityDescription":"50 g",
              "nutritionGrade":"B",
              "unitPrice":12.49,
              "inventoryQuantity":5
            }
            """);
        assertThat(createResponse.statusCode()).isEqualTo(201);
        assertThat(createResponse.headers().firstValue("location"))
            .hasValueSatisfying(location -> assertThat(location).startsWith("/api/v1/products/"));
        var productId = extractLong(ID_PATTERN, createResponse.body());
        assertThat(extractLong(VERSION_PATTERN, createResponse.body())).isZero();
        assertThat(createResponse.body()).contains("\"nutritionGrade\":\"b\"");

        var getResponse = request("GET", "/api/v1/products/" + productId, null);
        assertThat(getResponse.statusCode()).isEqualTo(200);
        assertThat(getResponse.body()).contains("Portfolio Protein Bar", "9000000000001");

        var listResponse = request("GET", "/api/v1/products?search=Portfolio&brand=Codex%20Foods"
            + "&category=Demo%20Snacks&status=ACTIVE&minPrice=10&maxPrice=20"
            + "&inStock=true&sort=productName", null);
        assertThat(listResponse.statusCode()).isEqualTo(200);
        assertThat(listResponse.body()).contains("\"totalElements\":1", "Portfolio Protein Bar");

        var updateResponse = request("PUT", "/api/v1/products/" + productId, """
            {
              "productName":"Portfolio Energy Bar",
              "brand":"Codex Foods",
              "primaryCategory":"Demo Snacks",
              "quantityDescription":"55 g",
              "nutritionGrade":"a",
              "unitPrice":15.99,
              "version":0
            }
            """);
        assertThat(updateResponse.statusCode()).isEqualTo(200);
        assertThat(updateResponse.body()).contains("Portfolio Energy Bar", "\"version\":1");

        var inventoryResponse = request("PATCH", "/api/v1/products/" + productId + "/inventory", """
            {"adjustment":-2,"version":1}
            """);
        assertThat(inventoryResponse.statusCode()).isEqualTo(200);
        assertThat(inventoryResponse.body()).contains("\"inventoryQuantity\":3", "\"version\":2");

        var statusResponse = request("PATCH", "/api/v1/products/" + productId + "/status", """
            {"status":"INACTIVE","version":2}
            """);
        assertThat(statusResponse.statusCode()).isEqualTo(200);
        assertThat(statusResponse.body()).contains("\"status\":\"INACTIVE\"", "\"version\":3");

        var barcodeResponse = request("GET", "/api/v1/products/by-barcode/9000000000001", null);
        assertThat(barcodeResponse.statusCode()).isEqualTo(200);
        assertThat(barcodeResponse.body()).contains("\"id\":" + productId);

        var lowStockResponse = request("GET",
            "/api/v1/products/low-stock?threshold=3&status=INACTIVE", null);
        assertThat(lowStockResponse.statusCode()).isEqualTo(200);
        assertThat(lowStockResponse.body()).contains("\"totalElements\":1", "Portfolio Energy Bar");

        var batchResponse = request("POST", "/api/v1/products/batch/status", """
            {"products":[{"id":%d,"version":3}],"status":"ACTIVE"}
            """.formatted(productId));
        assertThat(batchResponse.statusCode()).isEqualTo(200);
        assertThat(batchResponse.body()).contains("\"updatedCount\":1", "\"status\":\"ACTIVE\"");

        var deleteResponse = request("DELETE", "/api/v1/products/" + productId + "?version=4", null);
        assertThat(deleteResponse.statusCode()).isEqualTo(204);
        assertThat(request("GET", "/api/v1/products/" + productId, null).statusCode()).isEqualTo(404);
    }

    @Test
    void returnsStructuredValidationConflictInventoryAndStaleVersionErrors() throws Exception {
        var invalidResponse = request("POST", "/api/v1/products", """
            {
              "externalBarcode":"ABC",
              "productName":"",
              "unitPrice":-1,
              "inventoryQuantity":-1
            }
            """);
        assertThat(invalidResponse.statusCode()).isEqualTo(400);
        assertThat(invalidResponse.body()).contains("Request validation failed", "violations");

        var createResponse = request("POST", "/api/v1/products", """
            {
              "externalBarcode":"9000000000002",
              "productName":"Conflict Product",
              "unitPrice":4.99,
              "inventoryQuantity":2
            }
            """);
        assertThat(createResponse.statusCode()).isEqualTo(201);
        var productId = extractLong(ID_PATTERN, createResponse.body());

        var duplicateResponse = request("POST", "/api/v1/products", """
            {
              "externalBarcode":"9000000000002",
              "productName":"Duplicate Product",
              "unitPrice":5.99,
              "inventoryQuantity":1
            }
            """);
        assertThat(duplicateResponse.statusCode()).isEqualTo(409);
        assertThat(duplicateResponse.body()).contains("Product barcode 9000000000002 already exists");

        var staleResponse = request("PUT", "/api/v1/products/" + productId, """
            {
              "productName":"Stale Product",
              "unitPrice":7.99,
              "version":9
            }
            """);
        assertThat(staleResponse.statusCode()).isEqualTo(409);
        assertThat(staleResponse.body()).contains("request supplied version 9");

        var underflowResponse = request("PATCH",
            "/api/v1/products/" + productId + "/inventory", """
            {"adjustment":-10,"version":0}
            """);
        assertThat(underflowResponse.statusCode()).isEqualTo(409);
        assertThat(underflowResponse.body()).contains("quantity negative");
    }

    private HttpResponse<String> request(String method, String path, String body) throws Exception {
        var builder = HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:" + port + path))
            .header("Accept", "application/json")
            .header("X-Correlation-ID", "product-api-integration-test");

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
