package com.jobmatch.util;

import com.jobmatch.entity.Skill;
import com.jobmatch.service.skill.SkillCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Extracts known skills from resume/job free text using the skill catalog.
 *
 * Brute force: tokenize text, for each token scan all skills → O(T * S)
 * This approach: for each catalog term (longest first), regex whole-phrase match
 * → O(S * L) where L is text length; S is small (hundreds), practical and explainable.
 *
 * Tradeoff vs NLP/ML: no fuzzy "javascrpt" typos; catalog quality matters.
 * Benefit: deterministic, interview-friendly, no model dependency.
 */
@Component
@RequiredArgsConstructor
public class TextSkillParser {

    private final SkillCatalogService skillCatalogService;
    private final SkillNormalizer skillNormalizer;

    public Set<Skill> extractSkills(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return Set.of();
        }

        String haystack = rawText.toLowerCase(Locale.ROOT);
        Set<Skill> found = new LinkedHashSet<>();

        // Longest phrases first so "spring boot" wins over "spring"
        List<String> terms = new ArrayList<>(skillCatalogService.allLookupTerms());
        terms.sort(Comparator.comparingInt(String::length).reversed());

        for (String term : terms) {
            if (term.isBlank()) {
                continue;
            }
            Pattern pattern = wholePhrasePattern(term);
            if (pattern.matcher(haystack).find()) {
                skillCatalogService.resolveTerm(term).ifPresent(found::add);
            }
        }

        return found;
    }

    public Set<Skill> resolveExplicitSkills(List<String> skillNames) {
        Set<Skill> resolved = new LinkedHashSet<>();
        if (skillNames == null) {
            return resolved;
        }
        for (String name : skillNames) {
            String normalized = skillNormalizer.normalize(name);
            if (normalized.isEmpty()) {
                continue;
            }
            skillCatalogService.resolveOrCreate(normalized).ifPresent(resolved::add);
        }
        return resolved;
    }

    private Pattern wholePhrasePattern(String term) {
        // Word-boundary style match that also works for phrases with spaces / # / +
        String escaped = Pattern.quote(term);
        return Pattern.compile("(?<!\\p{Alnum})" + escaped + "(?!\\p{Alnum})", Pattern.CASE_INSENSITIVE);
    }
}
