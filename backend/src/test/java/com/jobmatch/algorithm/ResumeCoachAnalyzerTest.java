package com.jobmatch.algorithm;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ResumeCoachAnalyzerTest {

    @Test
    void detectsWeakPhrasesAndProducesRewrites() {
        String resume = """
                Software Engineer
                - Responsible for various backend services
                - Helped with API development and testing
                - Worked on database queries
                """;
        String job = """
                Looking for Java Spring Boot Kafka experience.
                Must know microservices, REST APIs, and SQL.
                Strong Java Java Spring Boot required.
                """;

        ResumeCoachAnalyzer.CoachReport report = ResumeCoachAnalyzer.analyze(
                resume,
                job,
                Set.of("java"),
                Set.of("spring boot", "kafka"),
                List.of("hibernate")
        );

        assertFalse(report.weakPhrases().isEmpty());
        assertTrue(report.weakPhrases().stream()
                .anyMatch(w -> w.phrase().toLowerCase().contains("responsible")));
        assertFalse(report.suggestedBulletRewrites().isEmpty());
        assertFalse(report.importantMissingKeywords().isEmpty());
        assertEquals(5, report.improvementActions().size());
        assertTrue(report.importantMissingKeywords().stream()
                .anyMatch(k -> k.keyword().toLowerCase().contains("spring")
                        || k.keyword().toLowerCase().contains("kafka")));
    }

    @Test
    void ranksMissingSkillsAsImportantKeywords() {
        List<ResumeCoachAnalyzer.KeywordHit> hits = ResumeCoachAnalyzer.importantMissingKeywords(
                "Built CRUD apps with Python",
                "Need Java Java Spring Boot Spring Boot microservices Kafka Kafka Kafka",
                Set.of("java", "spring boot", "kafka"),
                10
        );

        assertFalse(hits.isEmpty());
        assertTrue(hits.stream().anyMatch(h -> h.keyword().equalsIgnoreCase("kafka")));
    }
}
