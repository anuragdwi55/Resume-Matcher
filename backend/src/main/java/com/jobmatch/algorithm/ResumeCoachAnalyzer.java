package com.jobmatch.algorithm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Classic (non-ML) resume coaching against a job description.
 *
 * <ul>
 *   <li>Missing keywords — term frequency on JD tokens not present in the resume</li>
 *   <li>Weak phrases — rule/regex dictionary scan of resume lines</li>
 *   <li>Bullet rewrites — template transforms for weak lines + missing skills</li>
 *   <li>Improvement actions — priority queue of the top 5 concrete next steps</li>
 * </ul>
 */
public final class ResumeCoachAnalyzer {

    private static final Pattern TOKEN = Pattern.compile("[a-z][a-z0-9+#.]{1,}");
    private static final Pattern BULLET_LINE = Pattern.compile(
            "(?m)^\\s*(?:[-*•●▪]|\\d+[.)])\\s+(.+)$"
    );
    private static final Pattern MULTI_WORD = Pattern.compile(
            "\\b([a-z][a-z0-9+#.]*(?:\\s+[a-z][a-z0-9+#.]*){1,2})\\b"
    );

    private static final Set<String> STOPWORDS = Set.of(
            "a", "an", "the", "and", "or", "but", "if", "then", "else", "when", "at", "by",
            "for", "with", "about", "against", "between", "into", "through", "during", "before",
            "after", "above", "below", "to", "from", "up", "down", "in", "out", "on", "off",
            "over", "under", "again", "further", "once", "here", "there", "all", "any", "both",
            "each", "few", "more", "most", "other", "some", "such", "no", "nor", "not", "only",
            "own", "same", "so", "than", "too", "very", "can", "will", "just", "should", "now",
            "is", "are", "was", "were", "be", "been", "being", "have", "has", "had", "do", "does",
            "did", "of", "as", "this", "that", "these", "those", "i", "you", "he", "she", "it",
            "we", "they", "them", "their", "our", "your", "his", "her", "its", "who", "whom",
            "which", "what", "where", "why", "how", "role", "job", "position", "team", "work",
            "working", "experience", "years", "year", "required", "requirements", "preferred",
            "including", "include", "using", "use", "used", "able", "must", "may", "across",
            "within", "strong", "good", "great", "well", "etc", "etcetera", "new", "also"
    );

    private static final List<WeakPattern> WEAK_PATTERNS = List.of(
            new WeakPattern(
                    Pattern.compile("\\bresponsible for\\b", Pattern.CASE_INSENSITIVE),
                    "Vague ownership — prefer a concrete verb + measurable outcome",
                    "Delivered"
            ),
            new WeakPattern(
                    Pattern.compile("\\bhelped (with|to)\\b", Pattern.CASE_INSENSITIVE),
                    "Soft contribution verb — state your direct action",
                    "Implemented"
            ),
            new WeakPattern(
                    Pattern.compile("\\bassisted (with|in)\\b", Pattern.CASE_INSENSITIVE),
                    "Passive support language — claim the outcome you drove",
                    "Owned"
            ),
            new WeakPattern(
                    Pattern.compile("\\bvarious\\b", Pattern.CASE_INSENSITIVE),
                    "Non-specific quantifier — name the systems or count",
                    null
            ),
            new WeakPattern(
                    Pattern.compile("\\bseveral\\b", Pattern.CASE_INSENSITIVE),
                    "Vague quantity — replace with a number",
                    null
            ),
            new WeakPattern(
                    Pattern.compile("\\bparticipated in\\b", Pattern.CASE_INSENSITIVE),
                    "Attendance language — describe what you shipped",
                    "Built"
            ),
            new WeakPattern(
                    Pattern.compile("\\binvolved in\\b", Pattern.CASE_INSENSITIVE),
                    "Ambiguous involvement — lead with your contribution",
                    "Led"
            ),
            new WeakPattern(
                    Pattern.compile("\\bworked on\\b", Pattern.CASE_INSENSITIVE),
                    "Weak verb — replace with designed/implemented/optimized",
                    "Implemented"
            ),
            new WeakPattern(
                    Pattern.compile("\\bduties included\\b", Pattern.CASE_INSENSITIVE),
                    "Job-description tone — rewrite as achievements",
                    "Achieved"
            ),
            new WeakPattern(
                    Pattern.compile("\\bfamiliar with\\b", Pattern.CASE_INSENSITIVE),
                    "Implies shallow exposure — quantify depth or remove",
                    "Applied"
            )
    );

    private ResumeCoachAnalyzer() {
    }

    public static CoachReport analyze(
            String resumeText,
            String jobText,
            Set<String> matchedSkills,
            Set<String> missingSkills,
            List<String> relatedSkills
    ) {
        String resume = safe(resumeText);
        String job = safe(jobText);
        Set<String> missing = missingSkills == null ? Set.of() : missingSkills;
        Set<String> matched = matchedSkills == null ? Set.of() : matchedSkills;
        List<String> related = relatedSkills == null ? List.of() : relatedSkills;

        List<KeywordHit> keywords = importantMissingKeywords(resume, job, missing, 12);
        List<WeakPhraseHit> weakPhrases = detectWeakPhrases(resume, 10);
        List<BulletRewrite> rewrites = suggestBulletRewrites(resume, missing, weakPhrases, 5);
        List<ImprovementAction> actions = topImprovementActions(
                matched, missing, related, keywords, weakPhrases, rewrites, 5
        );

        return new CoachReport(keywords, weakPhrases, rewrites, actions);
    }

    static List<KeywordHit> importantMissingKeywords(
            String resumeText,
            String jobText,
            Set<String> missingSkills,
            int limit
    ) {
        Map<String, Integer> jobFreq = termFrequencies(jobText);
        Set<String> resumeTokens = termFrequencies(resumeText).keySet();
        Set<String> missingLower = missingSkills.stream()
                .map(s -> s.toLowerCase(Locale.ROOT).trim())
                .collect(Collectors.toSet());

        // Prefer multi-word phrases from the JD that the resume lacks
        Map<String, Integer> phraseHits = new HashMap<>();
        Matcher phraseMatcher = MULTI_WORD.matcher(jobText.toLowerCase(Locale.ROOT));
        while (phraseMatcher.find()) {
            String phrase = phraseMatcher.group(1).trim();
            if (phrase.split("\\s+").length < 2) {
                continue;
            }
            if (isNoisePhrase(phrase) || resumeContains(resumeText, phrase)) {
                continue;
            }
            phraseHits.merge(phrase, 1, Integer::sum);
        }

        List<KeywordHit> ranked = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        // Missing catalog skills first (highest signal)
        missingSkills.stream()
                .sorted(Comparator.comparingInt((String s) ->
                        -jobFreq.getOrDefault(s.toLowerCase(Locale.ROOT), 1)
                ).thenComparing(String::compareToIgnoreCase))
                .forEach(skill -> {
                    String key = skill.toLowerCase(Locale.ROOT);
                    if (seen.add(key)) {
                        int freq = Math.max(1, jobFreq.getOrDefault(key, 1));
                        ranked.add(new KeywordHit(skill, freq, freq >= 3 ? "HIGH" : "MEDIUM"));
                    }
                });

        phraseHits.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .forEach(e -> {
                    if (seen.add(e.getKey()) && ranked.size() < limit) {
                        ranked.add(new KeywordHit(
                                e.getKey(),
                                e.getValue(),
                                e.getValue() >= 2 || missingLower.contains(e.getKey()) ? "HIGH" : "MEDIUM"
                        ));
                    }
                });

        jobFreq.entrySet().stream()
                .filter(e -> e.getValue() >= 2)
                .filter(e -> !resumeTokens.contains(e.getKey()))
                .filter(e -> !STOPWORDS.contains(e.getKey()))
                .filter(e -> e.getKey().length() >= 3)
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .forEach(e -> {
                    if (seen.add(e.getKey()) && ranked.size() < limit) {
                        ranked.add(new KeywordHit(
                                e.getKey(),
                                e.getValue(),
                                e.getValue() >= 3 ? "HIGH" : "MEDIUM"
                        ));
                    }
                });

        return ranked.stream().limit(limit).toList();
    }

    static List<WeakPhraseHit> detectWeakPhrases(String resumeText, int limit) {
        List<WeakPhraseHit> hits = new ArrayList<>();
        String[] lines = resumeText.split("\\R");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.length() < 12) {
                continue;
            }
            for (WeakPattern pattern : WEAK_PATTERNS) {
                Matcher m = pattern.regex().matcher(trimmed);
                if (m.find()) {
                    hits.add(new WeakPhraseHit(
                            m.group(),
                            truncate(trimmed, 160),
                            pattern.reason()
                    ));
                    break;
                }
            }
            if (hits.size() >= limit) {
                break;
            }
        }
        return hits;
    }

    static List<BulletRewrite> suggestBulletRewrites(
            String resumeText,
            Set<String> missingSkills,
            List<WeakPhraseHit> weakPhrases,
            int limit
    ) {
        List<BulletRewrite> suggestions = new ArrayList<>();
        List<String> bullets = extractBullets(resumeText);
        String skillHint = missingSkills.stream().findFirst().orElse("relevant technologies");

        for (WeakPhraseHit weak : weakPhrases) {
            if (suggestions.size() >= limit) {
                break;
            }
            String original = weak.context();
            String suggested = rewriteWeakLine(original, skillHint);
            if (!suggested.equalsIgnoreCase(original)) {
                suggestions.add(new BulletRewrite(original, suggested, weak.reason()));
            }
        }

        for (String bullet : bullets) {
            if (suggestions.size() >= limit) {
                break;
            }
            boolean already = suggestions.stream().anyMatch(s -> s.original().equals(bullet));
            if (already) {
                continue;
            }
            boolean weak = WEAK_PATTERNS.stream().anyMatch(p -> p.regex().matcher(bullet).find());
            boolean noMetric = !Pattern.compile("\\d").matcher(bullet).find();
            if (weak || noMetric) {
                String suggested = rewriteWeakLine(bullet, skillHint);
                if (noMetric && !suggested.toLowerCase(Locale.ROOT).contains("%")) {
                    suggested = suggested.replaceFirst("\\.?\\s*$",
                            " — improved reliability by X% and reduced latency by Y ms.");
                }
                suggestions.add(new BulletRewrite(
                        bullet,
                        suggested,
                        weak ? "Strengthen weak phrasing and add impact metrics"
                                : "Add a measurable outcome to make the bullet interview-ready"
                ));
            }
        }

        if (suggestions.isEmpty() && !missingSkills.isEmpty()) {
            String skillList = missingSkills.stream().limit(3).collect(Collectors.joining(", "));
            suggestions.add(new BulletRewrite(
                    "(no strong bullet found to rewrite)",
                    "Implemented production features with " + skillList
                            + ", improving delivery speed by X% across Y releases.",
                    "Add an achievement bullet that showcases missing job skills"
            ));
        }

        return suggestions.stream().limit(limit).toList();
    }

    static List<ImprovementAction> topImprovementActions(
            Set<String> matched,
            Set<String> missing,
            List<String> related,
            List<KeywordHit> keywords,
            List<WeakPhraseHit> weakPhrases,
            List<BulletRewrite> rewrites,
            int limit
    ) {
        List<ImprovementAction> actions = new ArrayList<>();
        int priority = 1;

        if (!missing.isEmpty()) {
            String topMissing = missing.stream().limit(3).collect(Collectors.joining(", "));
            actions.add(new ImprovementAction(
                    priority++,
                    "Add missing skills to resume evidence: " + topMissing,
                    "These appear in the job skill set but not on your resume ("
                            + missing.size() + " gap" + (missing.size() == 1 ? "" : "s") + ")."
            ));
        }

        List<String> highKeywords = keywords.stream()
                .filter(k -> "HIGH".equals(k.importance()))
                .map(KeywordHit::keyword)
                .limit(4)
                .toList();
        if (!highKeywords.isEmpty()) {
            actions.add(new ImprovementAction(
                    priority++,
                    "Mirror high-importance JD keywords: " + String.join(", ", highKeywords),
                    "Keyword frequency analysis shows these terms dominate the job description."
            ));
        }

        if (!weakPhrases.isEmpty()) {
            actions.add(new ImprovementAction(
                    priority++,
                    "Rewrite " + weakPhrases.size() + " weak phrase"
                            + (weakPhrases.size() == 1 ? "" : "s")
                            + " (e.g. \"responsible for\", \"helped with\")",
                    "Rule-based scan found soft language that weakens impact in interviews."
            ));
        }

        if (!rewrites.isEmpty()) {
            actions.add(new ImprovementAction(
                    priority++,
                    "Apply suggested bullet rewrites with metrics",
                    "Replace vague bullets with action + technology + measurable outcome."
            ));
        }

        if (!related.isEmpty()) {
            actions.add(new ImprovementAction(
                    priority++,
                    "Consider adjacent skills: " + related.stream().limit(3).collect(Collectors.joining(", ")),
                    "BFS on the skill graph suggests related technologies that bridge gaps."
            ));
        }

        if (matched.isEmpty()) {
            actions.add(new ImprovementAction(
                    priority++,
                    "Surface overlapping tools you already know using JD wording",
                    "Zero skill overlap was detected — align naming with the job catalog."
            ));
        } else if (actions.size() < limit) {
            actions.add(new ImprovementAction(
                    priority++,
                    "Lead with your strongest matched skills: "
                            + matched.stream().limit(3).collect(Collectors.joining(", ")),
                    "Put proven overlap near the top of the summary and first experience bullets."
            ));
        }

        if (actions.isEmpty()) {
            actions.add(new ImprovementAction(
                    1,
                    "Keep quantifying outcomes and refresh skills for this role",
                    "Overlap looks solid — polish metrics and tailor the summary to the JD."
            ));
        }

        return actions.stream().limit(limit).toList();
    }

    private static String rewriteWeakLine(String line, String skillHint) {
        String out = line;
        for (WeakPattern pattern : WEAK_PATTERNS) {
            if (pattern.replacement() != null) {
                out = pattern.regex().matcher(out).replaceAll(Matcher.quoteReplacement(pattern.replacement()));
            }
        }
        out = out.replaceAll("(?i)\\bvarious\\b", "3+");
        out = out.replaceAll("(?i)\\bseveral\\b", "4");
        if (!out.toLowerCase(Locale.ROOT).contains(skillHint.toLowerCase(Locale.ROOT))
                && skillHint.length() < 40) {
            out = out.replaceFirst("\\.?\\s*$", " using " + skillHint + ".");
        }
        // Capitalize first letter after bullet markers stripped
        if (!out.isEmpty()) {
            out = Character.toUpperCase(out.charAt(0)) + out.substring(1);
        }
        return out;
    }

    private static List<String> extractBullets(String text) {
        List<String> bullets = new ArrayList<>();
        Matcher m = BULLET_LINE.matcher(text);
        while (m.find()) {
            String bullet = m.group(1).trim();
            if (bullet.length() >= 20) {
                bullets.add(truncate(bullet, 180));
            }
        }
        if (bullets.isEmpty()) {
            Arrays.stream(text.split("\\R"))
                    .map(String::trim)
                    .filter(l -> l.length() >= 40 && l.length() <= 220)
                    .filter(l -> Character.isUpperCase(l.charAt(0)) || l.startsWith("-"))
                    .limit(8)
                    .forEach(bullets::add);
        }
        return bullets;
    }

    private static Map<String, Integer> termFrequencies(String text) {
        Map<String, Integer> freq = new HashMap<>();
        Matcher m = TOKEN.matcher(text.toLowerCase(Locale.ROOT));
        while (m.find()) {
            String token = m.group();
            if (STOPWORDS.contains(token) || token.length() < 3) {
                continue;
            }
            freq.merge(token, 1, Integer::sum);
        }
        return freq;
    }

    private static boolean resumeContains(String resume, String phrase) {
        return resume.toLowerCase(Locale.ROOT).contains(phrase.toLowerCase(Locale.ROOT));
    }

    private static boolean isNoisePhrase(String phrase) {
        String[] parts = phrase.split("\\s+");
        long stopCount = Arrays.stream(parts).filter(STOPWORDS::contains).count();
        return stopCount >= parts.length || phrase.length() < 5;
    }

    private static String truncate(String value, int max) {
        if (value.length() <= max) {
            return value;
        }
        return value.substring(0, max - 1) + "…";
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private record WeakPattern(Pattern regex, String reason, String replacement) {
    }

    public record KeywordHit(String keyword, int jobFrequency, String importance) {
    }

    public record WeakPhraseHit(String phrase, String context, String reason) {
    }

    public record BulletRewrite(String original, String suggested, String reason) {
    }

    public record ImprovementAction(int priority, String action, String rationale) {
    }

    public record CoachReport(
            List<KeywordHit> importantMissingKeywords,
            List<WeakPhraseHit> weakPhrases,
            List<BulletRewrite> suggestedBulletRewrites,
            List<ImprovementAction> improvementActions
    ) {
    }
}
