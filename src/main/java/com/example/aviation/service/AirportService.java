package com.example.aviation.service;

import com.example.aviation.dto.AirportResponse;
import com.example.aviation.exception.AirportNotFoundException;
import com.example.aviation.exception.AirportServiceUnavailableException;
import com.example.aviation.exception.InvalidIcaoException;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

@Service
public class AirportService {

    private static final Logger log = LoggerFactory.getLogger(AirportService.class);

    private final AirportCacheService cacheService;
    private final CacheManager cacheManager;

    public AirportService(AirportCacheService cacheService, CacheManager cacheManager) {
        this.cacheService = cacheService;
        this.cacheManager = cacheManager;
    }

    @Retry(name = "aviation-weather")
    @CircuitBreaker(name = "aviation-weather", fallbackMethod = "getAirportFallback")
    @RateLimiter(name = "aviation-weather")
    @Bulkhead(name = "aviation-weather")
    public AirportResponse getAirport(String icao) {
        validateIcao(icao);
        log.info("Looking up airport for ICAO: {}", icao);
        return cacheService.fetch(icao);
    }

    @SuppressWarnings("unused")
    private AirportResponse getAirportFallback(String icao, CallNotPermittedException ex) {
        log.warn("Circuit breaker open for ICAO: {}. Checking stale cache...", icao);

        // Check Caffeine (L1)
        Cache cache = cacheManager.getCache("airports");
        if (cache != null) {
            AirportResponse cached = cache.get(icao, AirportResponse.class);
            if (cached != null) {
                log.info("Returning stale cached data for ICAO: {} (Caffeine)", icao);
                return cached;
            }
        }

        // Check H2 (L2 / persistent)
        AirportResponse dbCached = cacheService.findStaleInDb(icao);
        if (dbCached != null) {
            log.info("Returning stale cached data for ICAO: {} (H2)", icao);
            if (cache != null) {
                cache.put(icao, dbCached);
            }
            return dbCached;
        }

        log.warn("No cached data for ICAO: {}. Throwing 503.", icao);
        throw new AirportServiceUnavailableException("Service temporarily unavailable for ICAO: " + icao);
    }

    private void validateIcao(String icao) {
        if (icao == null || !icao.matches("^[A-Z]{4}$")) {
            throw new InvalidIcaoException("Invalid ICAO code: '" + icao + "'. Must be exactly 4 uppercase letters.");
        }
    }
}
