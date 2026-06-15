package com.example.aviation.service;

import com.example.aviation.persistence.AirportCacheRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Component
public class CacheWarmupScheduler {

    private static final Logger log = LoggerFactory.getLogger(CacheWarmupScheduler.class);

    private final AirportService airportService;
    private final AirportCacheRepository cacheRepository;

    private static final List<String> POPULAR_AIRPORTS = List.of(
            "KJFK", "KLAX", "KSFO", "EGLL", "LFPG",
            "RJTT", "OMDB", "VHHH", "WSSS", "SBGR"
    );

    public CacheWarmupScheduler(AirportService airportService, AirportCacheRepository cacheRepository) {
        this.airportService = airportService;
        this.cacheRepository = cacheRepository;
    }

    @Scheduled(cron = "0 0 6 * * *")
    public void warmupCache() {
        log.info("Warming up cache for {} popular airports", POPULAR_AIRPORTS.size());
        List<CompletableFuture<Void>> futures = POPULAR_AIRPORTS.stream()
                .map(icao -> CompletableFuture.runAsync(() -> {
                    try {
                        airportService.getAirport(icao);
                        log.debug("Cache warmed for {}", icao);
                    } catch (Exception e) {
                        log.warn("Failed to warm up cache for {}: {}", icao, e.getMessage());
                    }
                }))
                .toList();
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        log.info("Cache warm-up completed");
    }

    @Scheduled(cron = "0 0 2 * * *")
    @Transactional
    public void pruneOldCacheEntries() {
        Instant cutoff = Instant.now().minus(7, ChronoUnit.DAYS);
        log.info("Pruning H2 cache entries older than {}", cutoff);
        cacheRepository.deleteByFetchedAtBefore(cutoff);
        log.info("H2 cache prune completed");
    }
}
