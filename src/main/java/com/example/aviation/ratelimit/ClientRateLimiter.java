package com.example.aviation.ratelimit;

import com.example.aviation.exception.ClientRateLimitExceededException;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ClientRateLimiter {

    private static final String CONFIG_NAME = "per-client";

    private final RateLimiterRegistry registry;
    private final Map<String, RateLimiter> limiters = new ConcurrentHashMap<>();

    public ClientRateLimiter(RateLimiterRegistry registry) {
        this.registry = registry;
    }

    public void acquirePermission(String clientId) {
        RateLimiter limiter = limiters.computeIfAbsent(clientId, id ->
                registry.rateLimiter("client-" + id, CONFIG_NAME));
        if (!limiter.acquirePermission()) {
            throw new ClientRateLimitExceededException("Rate limit exceeded for client: " + clientId);
        }
    }
}
