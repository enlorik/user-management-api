package com.empress.usermanagementapi.service;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Tracks rate-limit trips (requests rejected by RateLimitFilter) in memory so
 * the admin dashboard can report real "Rate-limit trips (24h)" numbers.
 *
 * Trips are appended in roughly chronological order, so pruning only needs to
 * trim from the head of the deque instead of scanning the whole collection.
 */
@Component
public class RateLimitTrackingService {

    private record Trip(Instant timestamp, String endpoint) {
    }

    private final ConcurrentLinkedDeque<Trip> trips = new ConcurrentLinkedDeque<>();

    public void recordTrip(String endpoint) {
        trips.addLast(new Trip(Instant.now(), endpoint));
    }

    public long countTripsSince(Instant since) {
        pruneOlderThan(since);
        return trips.size();
    }

    public Map<String, Long> countTripsByEndpointSince(Instant since) {
        pruneOlderThan(since);
        Map<String, Long> counts = new ConcurrentHashMap<>();
        for (Trip trip : trips) {
            counts.merge(trip.endpoint(), 1L, Long::sum);
        }
        return counts;
    }

    private void pruneOlderThan(Instant since) {
        Trip oldest;
        while ((oldest = trips.peekFirst()) != null && oldest.timestamp().isBefore(since)) {
            trips.pollFirst();
        }
    }
}
