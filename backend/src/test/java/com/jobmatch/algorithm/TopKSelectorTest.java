package com.jobmatch.algorithm;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TopKSelectorTest {

    @Test
    void selectsHighestScoresWithoutFullSortOfAll() {
        List<TopKSelector.ScoredItem> candidates = List.of(
                new TopKSelector.ScoredItem(1, 0.2),
                new TopKSelector.ScoredItem(2, 0.9),
                new TopKSelector.ScoredItem(3, 0.5),
                new TopKSelector.ScoredItem(4, 0.8),
                new TopKSelector.ScoredItem(5, 0.1)
        );

        List<TopKSelector.ScoredItem> top = TopKSelector.selectTopK(candidates, 3);

        assertEquals(3, top.size());
        assertEquals(2L, top.get(0).id());
        assertEquals(4L, top.get(1).id());
        assertEquals(3L, top.get(2).id());
    }
}
