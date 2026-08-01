package com.jobmatch.service.dashboard;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobmatch.dto.request.RecommendJobsRequest;
import com.jobmatch.dto.response.CacheStatsResponse;
import com.jobmatch.dto.response.DashboardResponse;
import com.jobmatch.dto.response.MatchResponse;
import com.jobmatch.dto.response.RecommendationResponse;
import com.jobmatch.dto.response.SkillCountResponse;
import com.jobmatch.entity.MatchResult;
import com.jobmatch.entity.Resume;
import com.jobmatch.entity.User;
import com.jobmatch.exception.ResourceNotFoundException;
import com.jobmatch.repository.JobDescriptionRepository;
import com.jobmatch.repository.MatchResultRepository;
import com.jobmatch.repository.ResumeRepository;
import com.jobmatch.repository.SearchHistoryRepository;
import com.jobmatch.repository.UserRepository;
import com.jobmatch.security.SecurityUtils;
import com.jobmatch.service.matching.MatchingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DashboardService {

    private final UserRepository userRepository;
    private final ResumeRepository resumeRepository;
    private final JobDescriptionRepository jobDescriptionRepository;
    private final MatchResultRepository matchResultRepository;
    private final SearchHistoryRepository searchHistoryRepository;
    private final MatchingService matchingService;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard() {
        Long userId = SecurityUtils.currentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        long resumeCount = resumeRepository.countByUserId(userId);
        long myJobCount = jobDescriptionRepository.countByUserId(userId);
        long totalJobCount = jobDescriptionRepository.count();

        Page<MatchResult> matchPage = matchResultRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(0, 5)
        );
        long matchHistoryCount = matchPage.getTotalElements();

        long searchHistoryCount = searchHistoryRepository
                .findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, 1))
                .getTotalElements();

        List<MatchResponse> recentMatches = matchingService.history(0, 5).getContent();

        Double average = null;
        if (!matchPage.isEmpty()) {
            // Average over recent page + fetch a bit more for better signal
            Page<MatchResult> forAvg = matchResultRepository.findByUserIdOrderByCreatedAtDesc(
                    userId, PageRequest.of(0, 50)
            );
            average = forAvg.getContent().stream()
                    .mapToDouble(MatchResult::getJaccardScore)
                    .average()
                    .orElse(0.0);
            average = Math.round(average * 10_000.0) / 10_000.0;
        }

        Map<String, Long> missingFreq = new HashMap<>();
        Map<String, Long> matchedFreq = new HashMap<>();
        Page<MatchResult> forGaps = matchResultRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(0, 50)
        );
        for (MatchResult mr : forGaps) {
            for (String skill : readJsonList(mr.getMissingSkillsJson())) {
                missingFreq.merge(skill, 1L, Long::sum);
            }
            for (String skill : readJsonList(mr.getMatchedSkillsJson())) {
                matchedFreq.merge(skill, 1L, Long::sum);
            }
        }

        List<SkillCountResponse> commonMissing = topEntries(missingFreq, 8);
        List<SkillCountResponse> trendingMatched = topEntries(matchedFreq, 8);

        RecommendationResponse topRecs = null;
        Page<Resume> resumes = resumeRepository.findByUserId(userId, PageRequest.of(0, 1));
        if (!resumes.isEmpty()) {
            try {
                RecommendJobsRequest req = new RecommendJobsRequest();
                req.setResumeId(resumes.getContent().get(0).getId());
                req.setTopK(5);
                topRecs = matchingService.recommendJobs(req);
            } catch (Exception ex) {
                log.warn("Could not compute dashboard recommendations: {}", ex.getMessage());
            }
        }

        List<CacheStatsResponse> cacheStats = matchingService.cacheStats();

        return DashboardResponse.builder()
                .fullName(user.getFullName())
                .email(user.getEmail())
                .resumeCount(resumeCount)
                .myJobCount(myJobCount)
                .totalJobCount(totalJobCount)
                .matchHistoryCount(matchHistoryCount)
                .searchHistoryCount(searchHistoryCount)
                .averageMatchScore(average)
                .recentMatches(recentMatches)
                .commonMissingSkills(commonMissing)
                .trendingMatchedSkills(trendingMatched)
                .topRecommendedJobs(topRecs)
                .cacheStats(cacheStats)
                .build();
    }

    private List<SkillCountResponse> topEntries(Map<String, Long> freq, int limit) {
        return freq.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(limit)
                .map(e -> SkillCountResponse.builder().skill(e.getKey()).count(e.getValue()).build())
                .collect(Collectors.toList());
    }

    private List<String> readJsonList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
