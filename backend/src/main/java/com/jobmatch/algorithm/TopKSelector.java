package com.jobmatch.algorithm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.PriorityQueue;

/**
 * Top-K selection using a min-heap of size K.
 *
 * Brute force: score all N items, sort descending → O(N log N), keep first K
 * Optimized: maintain min-heap of size K → O(N log K)
 *
 * When K ≪ N (e.g. top 10 of 10_000 jobs), this is a clear win.
 *
 * Space: O(K)
 *
 * Tie-break: higher score wins; if equal, smaller id wins (stable demos).
 */
public final class TopKSelector {

    private TopKSelector() {
    }

    public record ScoredItem(long id, double score) {
    }

    public static List<ScoredItem> selectTopK(Iterable<ScoredItem> candidates, int k) {
        if (k <= 0 || candidates == null) {
            return List.of();
        }

        // Min-heap: root is the WORST among current top-K
        PriorityQueue<ScoredItem> minHeap = new PriorityQueue<>(
                Comparator.comparingDouble(ScoredItem::score)
                        .thenComparing(ScoredItem::id, Comparator.reverseOrder())
        );

        for (ScoredItem item : candidates) {
            if (item == null) {
                continue;
            }
            if (minHeap.size() < k) {
                minHeap.offer(item);
            } else {
                ScoredItem worst = minHeap.peek();
                if (worst != null && isBetter(item, worst)) {
                    minHeap.poll();
                    minHeap.offer(item);
                }
            }
        }

        List<ScoredItem> result = new ArrayList<>(minHeap);
        result.sort(Comparator.comparingDouble(ScoredItem::score).reversed()
                .thenComparing(ScoredItem::id));
        return List.copyOf(result);
    }

    private static boolean isBetter(ScoredItem candidate, ScoredItem currentWorst) {
        if (candidate.score() > currentWorst.score()) {
            return true;
        }
        if (Double.compare(candidate.score(), currentWorst.score()) == 0) {
            return candidate.id() < currentWorst.id();
        }
        return false;
    }

    /** Convenience overload when you have parallel id/score arrays mentally — prefer ScoredItem. */
    public static List<ScoredItem> selectTopK(List<Long> ids, List<Double> scores, int k) {
        Objects.requireNonNull(ids);
        Objects.requireNonNull(scores);
        if (ids.size() != scores.size()) {
            throw new IllegalArgumentException("ids and scores must have same size");
        }
        List<ScoredItem> items = new ArrayList<>(ids.size());
        for (int i = 0; i < ids.size(); i++) {
            items.add(new ScoredItem(ids.get(i), scores.get(i)));
        }
        return selectTopK(items, k);
    }
}
