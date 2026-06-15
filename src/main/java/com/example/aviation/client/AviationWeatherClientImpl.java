package com.example.aviation.client;

import com.example.aviation.dto.AirportResponse;
import com.example.aviation.exception.AirportNotFoundException;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class AviationWeatherClientImpl implements AviationWeatherClient {

    private static final Logger log = LoggerFactory.getLogger(AviationWeatherClientImpl.class);

    private final WebClient webClient;
    private final Timer upstreamTimer;

    public AviationWeatherClientImpl(
            WebClient.Builder webClientBuilder,
            @Value("${app.aviation-weather.base-url}") String baseUrl,
            @Value("${app.aviation-weather.user-agent}") String userAgent,
            MeterRegistry meterRegistry) {
        this.webClient = webClientBuilder
                .baseUrl(baseUrl)
                .defaultHeader("User-Agent", userAgent)
                .build();
        this.upstreamTimer = Timer.builder("aviation.upstream.request")
                .description("Upstream API request latency")
                .register(meterRegistry);
    }

    @Override
    public AirportResponse fetchAirport(String icao) {
        log.info("Fetching airport data for ICAO: {}", icao);

        Timer.Sample sample = Timer.start();
        List<Map<String, Object>> response = webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/data/airport")
                        .queryParam("ids", icao)
                        .queryParam("format", "json")
                        .build())
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, clientResponse -> {
                    log.warn("Upstream returned 4xx for ICAO {}: {}", icao, clientResponse.statusCode());
                    return Mono.error(new AirportNotFoundException("Airport not found for ICAO: " + icao));
                })
                .bodyToMono(new ParameterizedTypeReference<List<Map<String, Object>>>() {})
                .timeout(Duration.ofSeconds(5))
                .block();
        sample.stop(upstreamTimer);

        if (response == null || response.isEmpty()) {
            throw new AirportNotFoundException("Airport not found for ICAO: " + icao);
        }

        return mapToAirportResponse(response.get(0));
    }

    @SuppressWarnings("unchecked")
    private AirportResponse mapToAirportResponse(Map<String, Object> data) {
        String name = (String) data.getOrDefault("name", "");
        String city = extractCity(name);

        List<Map<String, Object>> runways = (List<Map<String, Object>>) data.get("runways");
        int runwayCount = runways != null ? runways.size() : 0;

        String tower = (String) data.getOrDefault("tower", "");
        boolean hasTower = "T".equalsIgnoreCase(tower);

        AirportResponse airport = new AirportResponse();
        airport.setIcao((String) data.get("icaoId"));
        airport.setIata((String) data.get("iataId"));
        airport.setName(name);
        airport.setCity(city);
        airport.setState((String) data.get("state"));
        airport.setCountry((String) data.get("country"));
        airport.setLatitude(toDouble(data.get("lat")));
        airport.setLongitude(toDouble(data.get("lon")));
        airport.setElevationFeet(toInt(data.get("elev")));
        airport.setHasTower(hasTower);
        airport.setRunwayCount(runwayCount);
        return airport;
    }

    private String extractCity(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        String[] parts = name.split("/");
        return parts.length > 0 ? parts[0].trim() : name.trim();
    }

    private Double toDouble(Object value) {
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        return null;
    }

    private Integer toInt(Object value) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return null;
    }
}
