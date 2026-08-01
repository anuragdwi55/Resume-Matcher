package com.jobmatch.algorithm;

import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Jaccard similarity on skill sets: |A ∩ B| / |A ∪ B|
 *
 * Brute force on raw text: nested string compares O(n * m)
 * Optimized: HashSet membership → build intersection/union in O(|A| + |B|)
 *
 * Space: O(|A| + |B|) for the working sets
 *
 * Why better for interviews: transparent score, easy matched/missing explanation,
 * no black-box ML.
 */
public final class JaccardSimilarity {

    private JaccardSimilarity() {
    }

    public static JaccardResult compute(Set<String> left, Set<String> right) {
        Set<String> a = normalizeSet(left);
        Set<String> b = normalizeSet(right);

        if (a.isEmpty() && b.isEmpty()) {
            return new JaccardResult(0.0, Set.of(), Set.of(), Set.of());
        }
        if (a.isEmpty() || b.isEmpty()) {
            // One side empty → score 0; missing = the other side's skills
            Set<String> missing = a.isEmpty() ? Set.copyOf(b) : Set.copyOf(a);
            // Convention for resume↔job: "missing" means in job but not in resume.
            // Caller should pass resume as left, job as right for that meaning.
            return new JaccardResult(0.0, Set.of(), Set.copyOf(b), a);
        }

        Set<String> intersection = new HashSet<>(a);
        intersection.retainAll(b);

        Set<String> union = new HashSet<>(a);
        union.addAll(b);

        double score = (double) intersection.size() / (double) union.size();

        // Skills in job (right) missing from resume (left)
        Set<String> missingFromLeft = new HashSet<>(b);
        missingFromLeft.removeAll(a);

        // Skills in resume not required by job (extra)
        Set<String> onlyInLeft = new HashSet<>(a);
        onlyInLeft.removeAll(b);

        return new JaccardResult(
                round4(score),
                Collections.unmodifiableSet(intersection),
                Collections.unmodifiableSet(missingFromLeft),
                Collections.unmodifiableSet(onlyInLeft)
        );
    }

    public static String explain(JaccardResult result) {
        return String.format(
                Locale.ROOT,
                "Jaccard score = |matched| / |union| = %d / %d = %.4f. Matched: %s. Missing (in job, not in resume): %s.",
                result.matched().size(),
                result.matched().size() + result.missingFromLeft().size() + result.onlyInLeft().size(),
                result.score(),
                result.matched().isEmpty() ? "none" : String.join(", ", result.matched()),
                result.missingFromLeft().isEmpty() ? "none" : String.join(", ", result.missingFromLeft())
        );
    }

    private static Set<String> normalizeSet(Set<String> input) {
        if (input == null || input.isEmpty()) {
            return Set.of();
        }
        return input.stream()
                .filter(Objects::nonNull)
                .map(s -> s.toLowerCase(Locale.ROOT).trim())
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(HashSet::new));
    }

    private static double round4(double value) {
        return Math.round(value * 10_000.0) / 10_000.0;
    }

    /**
     * @param matched           A ∩ B
     * @param missingFromLeft   in right but not left (job skills resume lacks)
     * @param onlyInLeft        in left but not right (resume extras)
     */
    public record JaccardResult(
            double score,
            Set<String> matched,
            Set<String> missingFromLeft,
            Set<String> onlyInLeft
    ) {
    }
}
