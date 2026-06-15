package com.example.aviation.config;

import com.example.aviation.persistence.AirportCacheRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

@Component
public class StartupHealthVerifier implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupHealthVerifier.class);

    private final DataSource dataSource;
    private final AirportCacheRepository cacheRepository;
    private final AviationWeatherProperties properties;

    public StartupHealthVerifier(DataSource dataSource,
                                 AirportCacheRepository cacheRepository,
                                 AviationWeatherProperties properties) {
        this.dataSource = dataSource;
        this.cacheRepository = cacheRepository;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        log.info("=== Aviation API Startup Verification ===");
        verifyDatabase();
        logConfiguration();
        log.info("=== Startup Verification Complete ===");
    }

    private void verifyDatabase() {
        try (Connection conn = dataSource.getConnection()) {
            if (conn.isValid(5)) {
                log.info("H2 database connection: HEALTHY");
            } else {
                log.warn("H2 database connection: UNRESPONSIVE");
            }
        } catch (Exception e) {
            log.error("H2 database connection: FAILED - {}", e.getMessage());
        }
    }

    private void logConfiguration() {
        log.info("Upstream base URL: {}", properties.getBaseUrl());
        log.info("Cache entries in H2: {}", cacheRepository.count());
    }
}
