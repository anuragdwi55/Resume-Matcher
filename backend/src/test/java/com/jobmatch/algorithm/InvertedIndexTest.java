package com.jobmatch.algorithm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvertedIndexTest {

    private InvertedIndex index;

    @BeforeEach
    void setUp() {
        index = new InvertedIndex();
        index.add(1L, List.of("java", "spring boot"));
        index.add(2L, List.of("java", "kafka"));
        index.add(3L, List.of("python", "django"));
    }

    @Test
    void intersectFindsDocsWithAllSkills() {
        Set<Long> result = index.intersect(List.of("java", "spring boot"));
        assertEquals(Set.of(1L), result);
    }

    @Test
    void unionFindsCandidatesSharingAnySkill() {
        Set<Long> result = index.union(List.of("java", "python"));
        assertEquals(Set.of(1L, 2L, 3L), result);
    }

    @Test
    void replaceDocumentUpdatesPostings() {
        index.replaceDocument(1L, List.of("python"));
        assertTrue(index.getDocumentIds("java").contains(2L));
        assertTrue(index.getDocumentIds("python").contains(1L));
        assertTrue(index.intersect(List.of("java", "spring boot")).isEmpty());
    }
}
