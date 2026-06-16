package com.example.aviation.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;

@Component
public class AviationWeatherHealthIndicator implements HealthIndicator {

    private static final Logger log = LoggerFactory.getLogger(AviationWeatherHealthIndicator.class);

    private final WebClient webClient;

    public AviationWeatherHealthIndicator(
            WebClient.Builder webClientBuilder,
            @Value("${app.aviation-weather.base-url}") String baseUrl) {
        this.webClient = webClientBuilder
                .baseUrl(baseUrl)
                .build();
    }

    @Override
    public Health health() {
        try {
            var response = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/data/airport")
                            .queryParam("ids", "KSFO")
                            .queryParam("format", "json")
                            .build())
                    .retrieve()
                    .toBodilessEntity()
                    .timeout(Duration.ofSeconds(10))
                    .block();

            return Health.up()
                    .withDetail("upstreamStatus", response.getStatusCode().value())
                    .build();
        } catch (Exception e) {
            log.warn("Upstream health check failed: {}", e.getMessage());
            return Health.down()
                    .withDetail("error", e.getClass().getSimpleName() + ": " + e.getMessage())
                    .build();
        }
    }
}
