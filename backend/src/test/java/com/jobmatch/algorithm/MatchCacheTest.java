package com.jobmatch.algorithm;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchCacheTest {

    @Test
    void tracksHitAndMiss() {
        MatchCache<String> cache = new MatchCache<>("test", 100, Duration.ofMinutes(5));

        assertTrue(cache.get("a").isEmpty());
        assertEquals(1, cache.missCount());

        cache.put("a", "value");
        assertEquals("value", cache.get("a").orElseThrow());
        assertEquals(1, cache.hitCount());
        assertEquals(1, cache.missCount());
    }
}
