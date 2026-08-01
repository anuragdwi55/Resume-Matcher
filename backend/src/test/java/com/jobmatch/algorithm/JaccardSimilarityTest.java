package com.jobmatch.algorithm;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JaccardSimilarityTest {

    @Test
    void computesScoreMatchedAndMissing() {
        Set<String> resume = Set.of("java", "spring boot", "sql");
        Set<String> job = Set.of("java", "kafka", "spring boot");

        JaccardSimilarity.JaccardResult result = JaccardSimilarity.compute(resume, job);

        // intersection = java, spring boot (2); union = 4 → 0.5
        assertEquals(0.5, result.score());
        assertEquals(Set.of("java", "spring boot"), result.matched());
        assertEquals(Set.of("kafka"), result.missingFromLeft());
        assertEquals(Set.of("sql"), result.onlyInLeft());
        assertTrue(JaccardSimilarity.explain(result).contains("0.5000"));
    }

    @Test
    void emptySetsGiveZero() {
        assertEquals(0.0, JaccardSimilarity.compute(Set.of(), Set.of("java")).score());
    }
}
