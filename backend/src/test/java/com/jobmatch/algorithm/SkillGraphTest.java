package com.jobmatch.algorithm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkillGraphTest {

    private SkillGraph graph;

    @BeforeEach
    void setUp() {
        graph = new SkillGraph();
        graph.addEdge("java", "spring boot");
        graph.addEdge("spring boot", "spring security");
        graph.addEdge("java", "junit");
        graph.addEdge("javascript", "react");
    }

    @Test
    void bfsFindsRelatedWithinDepth() {
        List<String> related = graph.related("java", 2);
        assertTrue(related.contains("spring boot"));
        assertTrue(related.contains("spring security"));
        assertTrue(related.contains("junit"));
    }

    @Test
    void shortestPathBetweenSkills() {
        List<String> path = graph.shortestPath("java", "spring security");
        assertEquals(List.of("java", "spring boot", "spring security"), path);
    }

    @Test
    void suggestForMissingExcludesKnown() {
        List<String> suggestions = graph.suggestForMissing(
                Set.of("spring boot"),
                Set.of("java"),
                1,
                10
        );
        assertTrue(suggestions.contains("spring security"));
        assertTrue(!suggestions.contains("java"));
    }
}
