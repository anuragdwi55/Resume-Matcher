package com.jobmatch.util;

import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Normalizes free-text skill tokens before catalog lookup / matching.
 *
 * Interview note:
 * Without normalization, "Java", "java", and "JAVA" look like different skills
 * and Jaccard scores become wrong.
 */
@Component
public class SkillNormalizer {

    public String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[\\u00A0\\s]+", " ")
                .replaceAll("[.]+$", "")
                .trim();
    }

    public boolean isBlank(String raw) {
        return normalize(raw).isEmpty();
    }
}
