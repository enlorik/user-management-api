package com.empress.usermanagementapi.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for RateLimitTrackingService.
 *
 * Tests cover:
 * - Counting trips within a time window
 * - Breaking down trip counts by endpoint
 * - Pruning trips that fall outside the requested window
 */
class RateLimitTrackingServiceTest {

    private RateLimitTrackingService rateLimitTrackingService;

    @BeforeEach
    void setUp() {
        rateLimitTrackingService = new RateLimitTrackingService();
    }

    @Test
    void testNoTripsRecordedReturnsZero() {
        Instant since = Instant.now().minusSeconds(3600);
        assertEquals(0, rateLimitTrackingService.countTripsSince(since));
        assertTrue(rateLimitTrackingService.countTripsByEndpointSince(since).isEmpty());
    }

    @Test
    void testCountsRecordedTripsWithinWindow() {
        rateLimitTrackingService.recordTrip("/login");
        rateLimitTrackingService.recordTrip("/register");
        rateLimitTrackingService.recordTrip("/login");

        Instant since = Instant.now().minusSeconds(60);
        assertEquals(3, rateLimitTrackingService.countTripsSince(since));
    }

    @Test
    void testBreaksDownTripsByEndpoint() {
        rateLimitTrackingService.recordTrip("/login");
        rateLimitTrackingService.recordTrip("/login");
        rateLimitTrackingService.recordTrip("/register");

        Map<String, Long> byEndpoint = rateLimitTrackingService.countTripsByEndpointSince(Instant.now().minusSeconds(60));

        assertEquals(2L, byEndpoint.get("/login"));
        assertEquals(1L, byEndpoint.get("/register"));
    }

    @Test
    void testTripsOutsideWindowAreNotCounted() {
        // Simulate an old trip by recording it, then asking for a window that
        // starts after it happened (i.e. the trip is now "in the past").
        rateLimitTrackingService.recordTrip("/login");

        Instant since = Instant.now().plusSeconds(60);
        assertEquals(0, rateLimitTrackingService.countTripsSince(since));
    }

    @Test
    void testOldTripsArePrunedAndDoNotLeakIntoLaterCounts() {
        rateLimitTrackingService.recordTrip("/login");

        // A window starting in the future excludes (and prunes) the trip above.
        assertEquals(0, rateLimitTrackingService.countTripsSince(Instant.now().plusSeconds(60)));

        // A fresh trip recorded after pruning should still be counted on its own.
        rateLimitTrackingService.recordTrip("/register");
        assertEquals(1, rateLimitTrackingService.countTripsSince(Instant.now().minusSeconds(60)));
    }
}
