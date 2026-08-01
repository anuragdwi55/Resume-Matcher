package com.jobmatch.service.matching;

import com.jobmatch.algorithm.JaccardSimilarity;
import com.jobmatch.algorithm.TopKSelector;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Lightweight pipeline test mirroring MatchingService scoring + Top-K.
 */
class MatchingPipelineTest {

    @Test
    void invertedIndexStyleCandidatesRankWithTopK() {
        Set<String> resume = Set.of("java", "spring boot", "sql");

        record Job(long id, Set<String> skills) {}
        List<Job> jobs = List.of(
                new Job(1, Set.of("java", "spring boot", "sql")),          // perfect
                new Job(2, Set.of("java", "kafka")),                       // weak
                new Job(3, Set.of("python", "django")),                    // none
                new Job(4, Set.of("java", "spring boot", "hibernate"))     // strong
        );

        // Candidate generation = union of resume skills against job skill sets
        List<TopKSelector.ScoredItem> scored = new ArrayList<>();
        for (Job job : jobs) {
            boolean shares = job.skills().stream().anyMatch(resume::contains);
            if (!shares) {
                continue;
            }
            double score = JaccardSimilarity.compute(resume, job.skills()).score();
            scored.add(new TopKSelector.ScoredItem(job.id(), score));
        }

        List<TopKSelector.ScoredItem> top = TopKSelector.selectTopK(scored, 2);
        assertEquals(2, top.size());
        assertEquals(1L, top.get(0).id());
        assertEquals(4L, top.get(1).id());
        assertTrue(top.stream().noneMatch(i -> i.id() == 3L));
    }
}
