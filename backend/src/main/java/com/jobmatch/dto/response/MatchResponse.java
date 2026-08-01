package com.jobmatch.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
@Builder
public class MatchResponse {

    private Long matchResultId;
    private Long resumeId;
    private String resumeTitle;
    private Long jobId;
    private String jobTitle;
    /** Jaccard similarity in [0, 1]. */
    private double jaccardScore;
    /** Convenience score out of 100 for product/UI requirements. */
    private int matchScore;
    private List<String> matchedSkills;
    private List<String> missingSkills;
    private List<String> relatedSkills;
    private List<KeywordInsightResponse> importantMissingKeywords;
    private List<WeakPhraseResponse> weakPhrases;
    private List<BulletRewriteResponse> suggestedBulletRewrites;
    private List<ImprovementActionResponse> improvementActions;
    private String explanation;
    private boolean cacheHit;
    private Instant createdAt;
}
