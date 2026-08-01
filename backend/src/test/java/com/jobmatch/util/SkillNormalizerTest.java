package com.jobmatch.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkillNormalizerTest {

    private final SkillNormalizer normalizer = new SkillNormalizer();

    @Test
    void normalizesCaseAndWhitespace() {
        assertEquals("spring boot", normalizer.normalize("  Spring Boot  "));
        assertEquals("java", normalizer.normalize("JAVA"));
        assertTrue(normalizer.isBlank("   "));
    }
}
