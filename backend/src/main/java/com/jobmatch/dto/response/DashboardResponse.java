package com.jobmatch.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class DashboardResponse {

    private String fullName;
    private String email;
    private long resumeCount;
    private long myJobCount;
    private long totalJobCount;
    private long matchHistoryCount;
    private long searchHistoryCount;
    private Double averageMatchScore;
    private List<MatchResponse> recentMatches;
    private List<SkillCountResponse> commonMissingSkills;
    private List<SkillCountResponse> trendingMatchedSkills;
    private RecommendationResponse topRecommendedJobs;
    private List<CacheStatsResponse> cacheStats;
}
