package com.empress.usermanagementapi.controller;

import com.empress.usermanagementapi.service.RateLimitTrackingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/**
 * REST controller exposing rate-limit trip stats for the admin dashboard.
 */
@RestController
@RequestMapping("/api/v1/rate-limits")
@Tag(name = "Rate Limits", description = "Rate-limit trip tracking for the admin dashboard")
public class RateLimitController {

    private static final Duration STATS_WINDOW = Duration.ofHours(24);

    private final RateLimitTrackingService rateLimitTrackingService;

    public RateLimitController(RateLimitTrackingService rateLimitTrackingService) {
        this.rateLimitTrackingService = rateLimitTrackingService;
    }

    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Get rate-limit trip stats",
        description = "Returns how many requests have been rejected by the rate limiter in the last 24 hours, broken down by endpoint."
    )
    public ResponseEntity<Map<String, Object>> getStats() {
        Instant since = Instant.now().minus(STATS_WINDOW);
        long trips24h = rateLimitTrackingService.countTripsSince(since);
        Map<String, Long> byEndpoint = rateLimitTrackingService.countTripsByEndpointSince(since);

        return ResponseEntity.ok(Map.of(
            "trips24h", trips24h,
            "byEndpoint", byEndpoint,
            "windowHours", STATS_WINDOW.toHours()
        ));
    }
}
