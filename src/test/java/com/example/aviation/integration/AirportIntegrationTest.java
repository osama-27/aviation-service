package com.example.aviation.integration;

import com.example.aviation.api.AirportApiResponse;
import com.example.aviation.persistence.AirportCacheRepository;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AirportIntegrationTest {

    private static MockWebServer mockWebServer;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) throws IOException {
        mockWebServer = new MockWebServer();
        mockWebServer.start();
        registry.add("app.aviation-weather.base-url", () -> mockWebServer.url("/").toString());
    }

    @AfterAll
    static void tearDown() throws IOException {
        mockWebServer.shutdown();
    }

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private AirportCacheRepository cacheRepository;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @BeforeEach
    void resetState() {
        Cache cache = cacheManager.getCache("airports");
        if (cache != null) {
            cache.clear();
        }
        cacheRepository.deleteAll();

        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("aviation-weather");
        cb.transitionToClosedState();
    }

    @Test
    @Order(1)
    void shouldFetchAirportSuccessfully() {
        String json = "[{\"icaoId\":\"KSFO\",\"iataId\":\"SFO\",\"name\":\"SAN FRANCISCO/SAN FRANCISCO INTL\",\"state\":\"CA\",\"country\":\"US\",\"lat\":37.6188,\"lon\":-122.3754,\"elev\":4,\"tower\":\"T\",\"runways\":[{\"id\":\"01L/19R\",\"dimension\":\"7650x200\",\"surface\":\"A\",\"alignment\":28}]}]";
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(json));

        var response = restTemplate.getForEntity(
                "http://localhost:" + port + "/api/v1/airports/KSFO",
                AirportApiResponse.class);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getIcao()).isEqualTo("KSFO");
        assertThat(response.getBody().getIata()).isEqualTo("SFO");
    }

    @Test
    @Order(2)
    void shouldReturn404ForUnknownAirport() {
        mockWebServer.enqueue(new MockResponse().setResponseCode(204));

        var response = restTemplate.getForEntity(
                "http://localhost:" + port + "/api/v1/airports/XXXX",
                String.class);

        assertThat(response.getStatusCode().value()).isEqualTo(404);
    }

    @Test
    @Order(3)
    void shouldReturn400ForInvalidIcao() {
        var response = restTemplate.getForEntity(
                "http://localhost:" + port + "/api/v1/airports/INVALID",
                String.class);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
    }

    @Test
    @Order(4)
    void shouldHandleUpstream5xx() {
        AtomicInteger callCount = new AtomicInteger(0);
        mockWebServer.setDispatcher(new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest request) {
                callCount.incrementAndGet();
                return new MockResponse().setResponseCode(503).setBody("Service Unavailable");
            }
        });

        var response = restTemplate.getForEntity(
                "http://localhost:" + port + "/api/v1/airports/KSFO",
                String.class);

        assertThat(response.getStatusCode().value()).isGreaterThanOrEqualTo(500);
        assertThat(callCount.get()).isGreaterThanOrEqualTo(1);
    }

    @Test
    @Order(5)
    void shouldUseCacheForRepeatedRequests() {
        String json = "[{\"icaoId\":\"KSFO\",\"iataId\":\"SFO\",\"name\":\"SAN FRANCISCO/SAN FRANCISCO INTL\",\"state\":\"CA\",\"country\":\"US\",\"lat\":37.6188,\"lon\":-122.3754,\"elev\":4,\"tower\":\"T\",\"runways\":[{\"id\":\"01L/19R\",\"dimension\":\"7650x200\",\"surface\":\"A\",\"alignment\":28}]}]";
        mockWebServer.setDispatcher(new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest request) {
                return new MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(json);
            }
        });

        int before = mockWebServer.getRequestCount();

        // First call hits upstream
        restTemplate.getForEntity(
                "http://localhost:" + port + "/api/v1/airports/KSFO",
                AirportApiResponse.class);
        int afterFirst = mockWebServer.getRequestCount();

        // Second call should hit cache (no additional upstream request)
        restTemplate.getForEntity(
                "http://localhost:" + port + "/api/v1/airports/KSFO",
                AirportApiResponse.class);
        int afterSecond = mockWebServer.getRequestCount();

        assertThat(afterFirst).isEqualTo(before + 1);
        assertThat(afterSecond).isEqualTo(afterFirst);
    }

    @Test
    @Order(6)
    void shouldRateLimitPerClient() {
        String json = "[{\"icaoId\":\"KSFO\",\"iataId\":\"SFO\",\"name\":\"SAN FRANCISCO/SAN FRANCISCO INTL\",\"state\":\"CA\",\"country\":\"US\",\"lat\":37.6188,\"lon\":-122.3754,\"elev\":4,\"tower\":\"T\",\"runways\":[{\"id\":\"01L/19R\",\"dimension\":\"7650x200\",\"surface\":\"A\",\"alignment\":28}]}]";
        mockWebServer.setDispatcher(new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest request) {
                return new MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(json);
            }
        });

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Client-Id", "test-client");
        HttpEntity<?> entity = new HttpEntity<>(headers);

        // 10 requests should succeed (per-client bucket)
        for (int i = 0; i < 10; i++) {
            var response = restTemplate.exchange(
                    "http://localhost:" + port + "/api/v1/airports/KSFO",
                    HttpMethod.GET,
                    entity,
                    String.class);
            assertThat(response.getStatusCode().value()).isEqualTo(200);
        }

        // 11th request should be rate limited
        var limitedResponse = restTemplate.exchange(
                "http://localhost:" + port + "/api/v1/airports/KSFO",
                HttpMethod.GET,
                entity,
                String.class);
        assertThat(limitedResponse.getStatusCode().value()).isEqualTo(429);
    }
}
