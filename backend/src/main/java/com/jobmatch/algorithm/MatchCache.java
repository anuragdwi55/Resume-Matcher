package com.jobmatch.algorithm;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Application-level cache for repeated match / search results.
 *
 * Brute force: recompute Jaccard / recommendations every request
 * Optimized: O(1) average lookup on cache hit
 *
 * Space: O(entries * payload size), bounded by maximumSize
 *
 * Tradeoff: stale results if underlying skills change → invalidate on writes.
 *
 * Interview tip: log hit vs miss so you can demo cache behavior.
 */
@Slf4j
public class MatchCache<V> {

    private final Cache<String, V> cache;
    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();
    private final String name;

    public MatchCache(String name, long maximumSize, Duration ttl) {
        this.name = Objects.requireNonNull(name);
        this.cache = Caffeine.newBuilder()
                .maximumSize(maximumSize)
                .expireAfterWrite(ttl)
                .recordStats()
                .build();
    }

    public Optional<V> get(String key) {
        V value = cache.getIfPresent(key);
        if (value != null) {
            hits.incrementAndGet();
            log.debug("[{}] CACHE HIT key={}", name, key);
            return Optional.of(value);
        }
        misses.incrementAndGet();
        log.debug("[{}] CACHE MISS key={}", name, key);
        return Optional.empty();
    }

    public void put(String key, V value) {
        if (key == null || value == null) {
            return;
        }
        cache.put(key, value);
        log.debug("[{}] CACHE PUT key={}", name, key);
    }

    public void invalidate(String key) {
        cache.invalidate(key);
    }

    public void invalidateAll() {
        cache.invalidateAll();
        log.info("[{}] CACHE CLEARED", name);
    }

    public long hitCount() {
        return hits.get();
    }

    public long missCount() {
        return misses.get();
    }

    public CacheStatsSnapshot stats() {
        return new CacheStatsSnapshot(name, hits.get(), misses.get(), cache.estimatedSize());
    }

    public record CacheStatsSnapshot(String name, long hits, long misses, long size) {
        public double hitRate() {
            long total = hits + misses;
            return total == 0 ? 0.0 : (double) hits / total;
        }
    }
}
