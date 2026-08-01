package com.jobmatch.service.matching;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobmatch.algorithm.AlgorithmIndexService;
import com.jobmatch.algorithm.JaccardSimilarity;
import com.jobmatch.algorithm.ResumeCoachAnalyzer;
import com.jobmatch.algorithm.TopKSelector;
import com.jobmatch.config.MatchingProperties;
import com.jobmatch.dto.request.MatchRequest;
import com.jobmatch.dto.request.RecommendJobsRequest;
import com.jobmatch.dto.request.RecommendResumesRequest;
import com.jobmatch.dto.response.BulletRewriteResponse;
import com.jobmatch.dto.response.CacheStatsResponse;
import com.jobmatch.dto.response.ImprovementActionResponse;
import com.jobmatch.dto.response.KeywordInsightResponse;
import com.jobmatch.dto.response.MatchResponse;
import com.jobmatch.dto.response.PageResponse;
import com.jobmatch.dto.response.RankedMatchResponse;
import com.jobmatch.dto.response.RecommendationResponse;
import com.jobmatch.dto.response.WeakPhraseResponse;
import com.jobmatch.entity.JobDescription;
import com.jobmatch.entity.MatchResult;
import com.jobmatch.entity.Resume;
import com.jobmatch.entity.Skill;
import com.jobmatch.entity.User;
import com.jobmatch.exception.ResourceNotFoundException;
import com.jobmatch.repository.JobDescriptionRepository;
import com.jobmatch.repository.MatchResultRepository;
import com.jobmatch.repository.ResumeRepository;
import com.jobmatch.repository.UserRepository;
import com.jobmatch.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Matching engine orchestration:
 * cache → inverted-index candidates → Jaccard → Top-K → BFS related skills
 * → classic resume coaching (keywords, weak phrases, rewrites, actions).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MatchingService {

    private final AlgorithmIndexService algorithmIndexService;
    private final MatchingProperties matchingProperties;
    private final ResumeRepository resumeRepository;
    private final JobDescriptionRepository jobDescriptionRepository;
    private final MatchResultRepository matchResultRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public MatchResponse match(MatchRequest request) {
        Long userId = SecurityUtils.currentUserId();
        Resume resume = loadOwnedResume(userId, request.getResumeId());
        JobDescription job = loadJob(request.getJobId());

        String cacheKey = algorithmIndexService.matchCacheKey(resume.getId(), job.getId());
        var cached = algorithmIndexService.getMatchCache().get(cacheKey);
        if (cached.isPresent() && cached.get() instanceof MatchResponse cachedResponse) {
            return MatchResponse.builder()
                    .matchResultId(cachedResponse.getMatchResultId())
                    .resumeId(cachedResponse.getResumeId())
                    .resumeTitle(cachedResponse.getResumeTitle())
                    .jobId(cachedResponse.getJobId())
                    .jobTitle(cachedResponse.getJobTitle())
                    .jaccardScore(cachedResponse.getJaccardScore())
                    .matchScore(cachedResponse.getMatchScore())
                    .matchedSkills(cachedResponse.getMatchedSkills())
                    .missingSkills(cachedResponse.getMissingSkills())
                    .relatedSkills(cachedResponse.getRelatedSkills())
                    .importantMissingKeywords(cachedResponse.getImportantMissingKeywords())
                    .weakPhrases(cachedResponse.getWeakPhrases())
                    .suggestedBulletRewrites(cachedResponse.getSuggestedBulletRewrites())
                    .improvementActions(cachedResponse.getImprovementActions())
                    .explanation(cachedResponse.getExplanation() + " [served from cache]")
                    .cacheHit(true)
                    .createdAt(cachedResponse.getCreatedAt())
                    .build();
        }

        ComputedMatch computed = compute(resume, job);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        MatchResult saved = matchResultRepository.save(MatchResult.builder()
                .user(user)
                .resume(resume)
                .job(job)
                .jaccardScore(computed.score())
                .matchedSkillsJson(toJson(computed.matched()))
                .missingSkillsJson(toJson(computed.missing()))
                .relatedSkillsJson(toJson(computed.related()))
                .coachAnalysisJson(toJsonObject(computed.coach()))
                .explanation(computed.explanation())
                .build());

        MatchResponse response = toMatchResponse(saved, resume, job, computed, false);
        algorithmIndexService.getMatchCache().put(cacheKey, response);
        return response;
    }

    @Transactional(readOnly = true)
    public RecommendationResponse recommendJobs(RecommendJobsRequest request) {
        Long userId = SecurityUtils.currentUserId();
        Resume resume = loadOwnedResume(userId, request.getResumeId());
        int k = resolveTopK(request.getTopK());

        String cacheKey = algorithmIndexService.recommendJobsCacheKey(resume.getId(), k);
        var cached = algorithmIndexService.getMatchCache().get(cacheKey);
        if (cached.isPresent() && cached.get() instanceof RecommendationResponse rec) {
            return RecommendationResponse.builder()
                    .sourceId(rec.getSourceId())
                    .sourceType(rec.getSourceType())
                    .topK(rec.getTopK())
                    .cacheHit(true)
                    .candidateCount(rec.getCandidateCount())
                    .strategy(rec.getStrategy() + " [cache hit]")
                    .results(rec.getResults())
                    .build();
        }

        Set<String> resumeSkills = skillNames(resume.getSkills());
        Set<Long> candidateIds = new HashSet<>(
                algorithmIndexService.getJobSkillIndex().union(resumeSkills)
        );

        String strategy = "inverted-index union → Jaccard → Top-K min-heap";
        if (candidateIds.isEmpty()) {
            candidateIds = jobDescriptionRepository.findAll().stream()
                    .map(JobDescription::getId)
                    .collect(Collectors.toSet());
            strategy = "fallback full scan → Jaccard → Top-K (no inverted-index hits)";
        }

        List<TopKSelector.ScoredItem> scored = new ArrayList<>();
        List<RankedMatchResponse> details = new ArrayList<>();

        for (Long jobId : candidateIds) {
            JobDescription job = jobDescriptionRepository.findByIdWithSkills(jobId).orElse(null);
            if (job == null) {
                continue;
            }
            ComputedMatch computed = compute(resume, job);
            scored.add(new TopKSelector.ScoredItem(jobId, computed.score()));
            details.add(toRanked(job.getId(), job.getTitle(), computed));
        }

        List<TopKSelector.ScoredItem> top = TopKSelector.selectTopK(scored, k);
        Set<Long> topIds = top.stream().map(TopKSelector.ScoredItem::id).collect(Collectors.toSet());

        List<RankedMatchResponse> results = details.stream()
                .filter(d -> topIds.contains(d.getId()))
                .sorted(Comparator.comparingDouble(RankedMatchResponse::getJaccardScore).reversed()
                        .thenComparing(RankedMatchResponse::getId))
                .limit(k)
                .toList();

        RecommendationResponse response = RecommendationResponse.builder()
                .sourceId(resume.getId())
                .sourceType("RESUME")
                .topK(k)
                .cacheHit(false)
                .candidateCount(candidateIds.size())
                .strategy(strategy)
                .results(results)
                .build();

        algorithmIndexService.getMatchCache().put(cacheKey, response);
        return response;
    }

    @Transactional(readOnly = true)
    public RecommendationResponse recommendResumes(RecommendResumesRequest request) {
        JobDescription job = loadJob(request.getJobId());
        int k = resolveTopK(request.getTopK());

        String cacheKey = algorithmIndexService.recommendResumesCacheKey(job.getId(), k);
        var cached = algorithmIndexService.getMatchCache().get(cacheKey);
        if (cached.isPresent() && cached.get() instanceof RecommendationResponse rec) {
            return RecommendationResponse.builder()
                    .sourceId(rec.getSourceId())
                    .sourceType(rec.getSourceType())
                    .topK(rec.getTopK())
                    .cacheHit(true)
                    .candidateCount(rec.getCandidateCount())
                    .strategy(rec.getStrategy() + " [cache hit]")
                    .results(rec.getResults())
                    .build();
        }

        Set<String> jobSkills = skillNames(job.getSkills());
        Set<Long> candidateIds = new HashSet<>(
                algorithmIndexService.getResumeSkillIndex().union(jobSkills)
        );

        String strategy = "inverted-index union → Jaccard → Top-K min-heap";
        if (candidateIds.isEmpty()) {
            candidateIds = resumeRepository.findAll().stream()
                    .map(Resume::getId)
                    .collect(Collectors.toSet());
            strategy = "fallback full scan → Jaccard → Top-K (no inverted-index hits)";
        }

        List<TopKSelector.ScoredItem> scored = new ArrayList<>();
        List<RankedMatchResponse> details = new ArrayList<>();

        for (Long resumeId : candidateIds) {
            Resume resume = resumeRepository.findByIdWithSkills(resumeId).orElse(null);
            if (resume == null) {
                continue;
            }
            ComputedMatch computed = compute(resume, job);
            scored.add(new TopKSelector.ScoredItem(resumeId, computed.score()));
            details.add(toRanked(resume.getId(), resume.getTitle(), computed));
        }

        List<TopKSelector.ScoredItem> top = TopKSelector.selectTopK(scored, k);
        Set<Long> topIds = top.stream().map(TopKSelector.ScoredItem::id).collect(Collectors.toSet());

        List<RankedMatchResponse> results = details.stream()
                .filter(d -> topIds.contains(d.getId()))
                .sorted(Comparator.comparingDouble(RankedMatchResponse::getJaccardScore).reversed()
                        .thenComparing(RankedMatchResponse::getId))
                .limit(k)
                .toList();

        RecommendationResponse response = RecommendationResponse.builder()
                .sourceId(job.getId())
                .sourceType("JOB")
                .topK(k)
                .cacheHit(false)
                .candidateCount(candidateIds.size())
                .strategy(strategy)
                .results(results)
                .build();

        algorithmIndexService.getMatchCache().put(cacheKey, response);
        return response;
    }

    @Transactional(readOnly = true)
    public PageResponse<MatchResponse> history(int page, int size) {
        Long userId = SecurityUtils.currentUserId();
        Page<MatchResult> result = matchResultRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(page, size)
        );

        List<MatchResponse> content = result.getContent().stream()
                .map(this::toHistoryResponse)
                .toList();

        return PageResponse.<MatchResponse>builder()
                .content(content)
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .build();
    }

    public List<CacheStatsResponse> cacheStats() {
        var match = algorithmIndexService.getMatchCache().stats();
        var search = algorithmIndexService.getSearchCache().stats();
        return List.of(
                CacheStatsResponse.builder()
                        .name(match.name())
                        .hits(match.hits())
                        .misses(match.misses())
                        .size(match.size())
                        .hitRate(match.hitRate())
                        .build(),
                CacheStatsResponse.builder()
                        .name(search.name())
                        .hits(search.hits())
                        .misses(search.misses())
                        .size(search.size())
                        .hitRate(search.hitRate())
                        .build()
        );
    }

    public List<String> relatedSkills(String skill, Integer depth) {
        int d = depth == null ? matchingProperties.getRelatedSkillDepth() : Math.max(1, depth);
        return algorithmIndexService.getSkillGraph().related(skill, d);
    }

    private ComputedMatch compute(Resume resume, JobDescription job) {
        Set<String> resumeSkills = skillNames(resume.getSkills());
        Set<String> jobSkills = skillNames(job.getSkills());

        JaccardSimilarity.JaccardResult jaccard = JaccardSimilarity.compute(resumeSkills, jobSkills);
        List<String> related = algorithmIndexService.getSkillGraph().suggestForMissing(
                jaccard.missingFromLeft(),
                resumeSkills,
                matchingProperties.getRelatedSkillDepth(),
                10
        );

        ResumeCoachAnalyzer.CoachReport coach = ResumeCoachAnalyzer.analyze(
                resume.getRawText(),
                job.getRawText(),
                jaccard.matched(),
                jaccard.missingFromLeft(),
                related
        );

        String explanation = JaccardSimilarity.explain(jaccard);
        if (!related.isEmpty()) {
            explanation += " Related skills to consider learning next: " + String.join(", ", related) + ".";
        }
        if (!coach.improvementActions().isEmpty()) {
            explanation += " Top improvement: " + coach.improvementActions().get(0).action() + ".";
        }

        return new ComputedMatch(
                jaccard.score(),
                jaccard.matched(),
                jaccard.missingFromLeft(),
                related,
                coach,
                explanation
        );
    }

    private MatchResponse toMatchResponse(
            MatchResult saved,
            Resume resume,
            JobDescription job,
            ComputedMatch computed,
            boolean cacheHit
    ) {
        return MatchResponse.builder()
                .matchResultId(saved.getId())
                .resumeId(resume.getId())
                .resumeTitle(resume.getTitle())
                .jobId(job.getId())
                .jobTitle(job.getTitle())
                .jaccardScore(computed.score())
                .matchScore(toScoreOutOf100(computed.score()))
                .matchedSkills(sorted(computed.matched()))
                .missingSkills(sorted(computed.missing()))
                .relatedSkills(computed.related())
                .importantMissingKeywords(toKeywordResponses(computed.coach()))
                .weakPhrases(toWeakPhraseResponses(computed.coach()))
                .suggestedBulletRewrites(toRewriteResponses(computed.coach()))
                .improvementActions(toActionResponses(computed.coach()))
                .explanation(computed.explanation())
                .cacheHit(cacheHit)
                .createdAt(saved.getCreatedAt())
                .build();
    }

    private RankedMatchResponse toRanked(Long id, String title, ComputedMatch computed) {
        return RankedMatchResponse.builder()
                .id(id)
                .title(title)
                .jaccardScore(computed.score())
                .matchedSkills(sorted(computed.matched()))
                .missingSkills(sorted(computed.missing()))
                .relatedSkills(computed.related())
                .explanation(computed.explanation())
                .build();
    }

    private MatchResponse toHistoryResponse(MatchResult result) {
        Resume resume = result.getResume();
        JobDescription job = result.getJob();
        Long resumeId = resume != null ? resume.getId() : null;
        String resumeTitle = resume != null ? resume.getTitle() : null;
        Long jobId = job != null ? job.getId() : null;
        String jobTitle = job != null ? job.getTitle() : null;

        CoachPayload coach = fromCoachJson(result.getCoachAnalysisJson());

        return MatchResponse.builder()
                .matchResultId(result.getId())
                .resumeId(resumeId)
                .resumeTitle(resumeTitle)
                .jobId(jobId)
                .jobTitle(jobTitle)
                .jaccardScore(result.getJaccardScore())
                .matchScore(toScoreOutOf100(result.getJaccardScore()))
                .matchedSkills(fromJson(result.getMatchedSkillsJson()))
                .missingSkills(fromJson(result.getMissingSkillsJson()))
                .relatedSkills(fromJson(result.getRelatedSkillsJson()))
                .importantMissingKeywords(coach.importantMissingKeywords())
                .weakPhrases(coach.weakPhrases())
                .suggestedBulletRewrites(coach.suggestedBulletRewrites())
                .improvementActions(coach.improvementActions())
                .explanation(result.getExplanation())
                .cacheHit(false)
                .createdAt(result.getCreatedAt())
                .build();
    }

    private List<KeywordInsightResponse> toKeywordResponses(ResumeCoachAnalyzer.CoachReport coach) {
        return coach.importantMissingKeywords().stream()
                .map(k -> KeywordInsightResponse.builder()
                        .keyword(k.keyword())
                        .jobFrequency(k.jobFrequency())
                        .importance(k.importance())
                        .build())
                .toList();
    }

    private List<WeakPhraseResponse> toWeakPhraseResponses(ResumeCoachAnalyzer.CoachReport coach) {
        return coach.weakPhrases().stream()
                .map(w -> WeakPhraseResponse.builder()
                        .phrase(w.phrase())
                        .context(w.context())
                        .reason(w.reason())
                        .build())
                .toList();
    }

    private List<BulletRewriteResponse> toRewriteResponses(ResumeCoachAnalyzer.CoachReport coach) {
        return coach.suggestedBulletRewrites().stream()
                .map(r -> BulletRewriteResponse.builder()
                        .original(r.original())
                        .suggested(r.suggested())
                        .reason(r.reason())
                        .build())
                .toList();
    }

    private List<ImprovementActionResponse> toActionResponses(ResumeCoachAnalyzer.CoachReport coach) {
        return coach.improvementActions().stream()
                .map(a -> ImprovementActionResponse.builder()
                        .priority(a.priority())
                        .action(a.action())
                        .rationale(a.rationale())
                        .build())
                .toList();
    }

    private CoachPayload toPayload(ResumeCoachAnalyzer.CoachReport coach) {
        return new CoachPayload(
                toKeywordResponses(coach),
                toWeakPhraseResponses(coach),
                toRewriteResponses(coach),
                toActionResponses(coach)
        );
    }

    private Resume loadOwnedResume(Long userId, Long resumeId) {
        return resumeRepository.findByUserIdAndIdWithSkills(userId, resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found: " + resumeId));
    }

    private JobDescription loadJob(Long jobId) {
        return jobDescriptionRepository.findByIdWithSkills(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found: " + jobId));
    }

    private int resolveTopK(Integer topK) {
        if (topK == null) {
            return matchingProperties.getDefaultTopK();
        }
        return topK;
    }

    private int toScoreOutOf100(Double score) {
        if (score == null) {
            return 0;
        }
        return (int) Math.round(score * 100.0);
    }

    private Set<String> skillNames(Set<Skill> skills) {
        if (skills == null) {
            return Set.of();
        }
        return skills.stream().map(Skill::getName).collect(Collectors.toSet());
    }

    private List<String> sorted(Set<String> skills) {
        return skills.stream().sorted().toList();
    }

    private String toJson(List<String> values) {
        try {
            return objectMapper.writeValueAsString(values);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }

    private String toJson(Set<String> values) {
        return toJson(sorted(values));
    }

    private String toJsonObject(ResumeCoachAnalyzer.CoachReport coach) {
        try {
            return objectMapper.writeValueAsString(toPayload(coach));
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    private List<String> fromJson(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }

    private CoachPayload fromCoachJson(String json) {
        if (json == null || json.isBlank()) {
            return CoachPayload.empty();
        }
        try {
            CoachPayload payload = objectMapper.readValue(json, CoachPayload.class);
            return payload == null ? CoachPayload.empty() : payload.normalized();
        } catch (JsonProcessingException e) {
            return CoachPayload.empty();
        }
    }

    private record ComputedMatch(
            double score,
            Set<String> matched,
            Set<String> missing,
            List<String> related,
            ResumeCoachAnalyzer.CoachReport coach,
            String explanation
    ) {
    }

    /**
     * Jackson-friendly coaching payload persisted on MatchResult.
     */
    public record CoachPayload(
            List<KeywordInsightResponse> importantMissingKeywords,
            List<WeakPhraseResponse> weakPhrases,
            List<BulletRewriteResponse> suggestedBulletRewrites,
            List<ImprovementActionResponse> improvementActions
    ) {
        static CoachPayload empty() {
            return new CoachPayload(List.of(), List.of(), List.of(), List.of());
        }

        CoachPayload normalized() {
            return new CoachPayload(
                    importantMissingKeywords == null ? List.of() : importantMissingKeywords,
                    weakPhrases == null ? List.of() : weakPhrases,
                    suggestedBulletRewrites == null ? List.of() : suggestedBulletRewrites,
                    improvementActions == null ? List.of() : improvementActions
            );
        }
    }
}
