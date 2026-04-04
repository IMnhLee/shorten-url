package com.shortenurl.integration;

import com.shortenurl.dto.UrlResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.*;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import org.awaitility.Awaitility;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class UrlShortenerIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    TestRestTemplate restTemplate;

    @Test
    void fullLifecycle_createRedirectStatsDelete() {
        // Create a short URL
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> createRequest = new HttpEntity<>("{\"url\": \"https://example.com\"}", headers);

        ResponseEntity<UrlResponse> createResponse = restTemplate.postForEntity("/api/urls", createRequest, UrlResponse.class);
        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String shortCode = createResponse.getBody().shortCode();
        assertThat(shortCode).isNotBlank();

        // Get URL details
        ResponseEntity<UrlResponse> getResponse = restTemplate.getForEntity("/api/urls/" + shortCode, UrlResponse.class);
        assertThat(getResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getResponse.getBody().originalUrl()).isEqualTo("https://example.com");

        // Redirect — use a template that explicitly does not follow redirects
        TestRestTemplate noRedirectTemplate = restTemplate.withRequestFactorySettings(
                ClientHttpRequestFactorySettings.defaults().withRedirects(ClientHttpRequestFactorySettings.Redirects.DONT_FOLLOW));
        ResponseEntity<Void> redirectResponse = noRedirectTemplate.getForEntity("/" + shortCode, Void.class);
        assertThat(redirectResponse.getStatusCode()).isEqualTo(HttpStatus.FOUND);
        assertThat(redirectResponse.getHeaders().getLocation().toString()).isEqualTo("https://example.com");

        // Wait for async click to be recorded (up to 3 seconds)
        Awaitility.await()
                .atMost(3, TimeUnit.SECONDS)
                .pollInterval(100, TimeUnit.MILLISECONDS)
                .untilAsserted(() -> {
                    ResponseEntity<Map> statsResponse = restTemplate.getForEntity("/api/urls/" + shortCode + "/stats", Map.class);
                    assertThat(statsResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
                    assertThat((Integer) statsResponse.getBody().get("totalClicks")).isEqualTo(1);
                });

        // Delete
        restTemplate.delete("/api/urls/" + shortCode);

        // Verify deleted
        ResponseEntity<Void> deletedResponse = restTemplate.getForEntity("/" + shortCode, Void.class);
        assertThat(deletedResponse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void createUrl_returns400ForInvalidUrl() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> request = new HttpEntity<>("{\"url\": \"not-a-url\"}", headers);

        ResponseEntity<Map> response = restTemplate.postForEntity("/api/urls", request, Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void listUrls_returnsPaginatedResults() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        restTemplate.postForEntity("/api/urls", new HttpEntity<>("{\"url\": \"https://one.com\"}", headers), UrlResponse.class);
        restTemplate.postForEntity("/api/urls", new HttpEntity<>("{\"url\": \"https://two.com\"}", headers), UrlResponse.class);

        ResponseEntity<Map> listResponse = restTemplate.getForEntity("/api/urls?page=0&size=10", Map.class);
        assertThat(listResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(listResponse.getBody()).containsKey("content");
    }
}
