package com.example.aviation.service;

import com.example.aviation.client.AviationWeatherClient;
import com.example.aviation.dto.AirportResponse;
import com.example.aviation.persistence.AirportCacheEntity;
import com.example.aviation.persistence.AirportCacheRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

@Service
public class AirportCacheService {

    private static final Logger log = LoggerFactory.getLogger(AirportCacheService.class);

    private final AviationWeatherClient client;
    private final AirportCacheRepository repository;
    private final ObjectMapper objectMapper;
    private final Counter cacheHitCounter;
    private final Counter cacheMissCounter;

    public AirportCacheService(AviationWeatherClient client,
                               AirportCacheRepository repository,
                               ObjectMapper objectMapper,
                               MeterRegistry meterRegistry) {
        this.client = client;
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.cacheHitCounter = Counter.builder("aviation.cache.hit")
                .description("Cache hit counter")
                .register(meterRegistry);
        this.cacheMissCounter = Counter.builder("aviation.cache.miss")
                .description("Cache miss counter")
                .register(meterRegistry);
    }

    @Cacheable(value = "airports", key = "#icao", unless = "#result == null")
    public AirportResponse fetch(String icao) {
        AirportResponse response = client.fetchAirport(icao);
        persistToDb(icao, response);
        return response;
    }

    public AirportResponse findStaleInDb(String icao) {
        Optional<AirportCacheEntity> entity = repository.findById(icao);
        if (entity.isPresent()) {
            cacheHitCounter.increment();
        } else {
            cacheMissCounter.increment();
        }
        return entity.map(this::parseEntity).orElse(null);
    }

    private void persistToDb(String icao, AirportResponse response) {
        try {
            String json = objectMapper.writeValueAsString(response);
            repository.save(new AirportCacheEntity(icao, json, Instant.now()));
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize cache entry for {}: {}", icao, e.getMessage());
        }
    }

    private AirportResponse parseEntity(AirportCacheEntity entity) {
        try {
            return objectMapper.readValue(entity.getJsonData(), AirportResponse.class);
        } catch (JsonProcessingException e) {
            log.warn("Failed to deserialize cache entry for {}: {}", entity.getIcao(), e.getMessage());
            return null;
        }
    }
}
