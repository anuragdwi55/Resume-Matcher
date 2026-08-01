package com.jobmatch.service.search;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobmatch.algorithm.AlgorithmIndexService;
import com.jobmatch.dto.response.AutocompleteResponse;
import com.jobmatch.dto.response.PageResponse;
import com.jobmatch.dto.response.SearchHitResponse;
import com.jobmatch.dto.response.SearchResponse;
import com.jobmatch.entity.JobDescription;
import com.jobmatch.entity.Resume;
import com.jobmatch.entity.SearchHistory;
import com.jobmatch.entity.SearchQueryType;
import com.jobmatch.entity.Skill;
import com.jobmatch.entity.User;
import com.jobmatch.exception.ResourceNotFoundException;
import com.jobmatch.repository.JobDescriptionRepository;
import com.jobmatch.repository.ResumeRepository;
import com.jobmatch.repository.SearchHistoryRepository;
import com.jobmatch.repository.UserRepository;
import com.jobmatch.security.SecurityUtils;
import com.jobmatch.util.SkillNormalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SearchService {

    private final AlgorithmIndexService algorithmIndexService;
    private final JobDescriptionRepository jobDescriptionRepository;
    private final ResumeRepository resumeRepository;
    private final SearchHistoryRepository searchHistoryRepository;
    private final UserRepository userRepository;
    private final SkillNormalizer skillNormalizer;
    private final ObjectMapper objectMapper;

    public AutocompleteResponse autocomplete(String query, String type, int limit) {
        String safeType = type == null ? "SKILL" : type.toUpperCase(Locale.ROOT);
        int safeLimit = Math.min(Math.max(limit, 1), 20);

        List<String> suggestions;
        if ("TITLE".equals(safeType)) {
            suggestions = algorithmIndexService.getTitleTrie().autocomplete(query, safeLimit);
        } else {
            suggestions = algorithmIndexService.getSkillTrie().autocomplete(query, safeLimit);
        }

        return AutocompleteResponse.builder()
                .query(query)
                .type(safeType)
                .suggestions(suggestions)
                .build();
    }

    @Transactional
    public SearchResponse search(
            String q,
            String target,
            String mode,
            String location,
            Integer expMin,
            Integer expMax,
            int limit
    ) {
        String safeTarget = target == null ? "JOB" : target.toUpperCase(Locale.ROOT);
        String safeMode = mode == null ? "OR" : mode.toUpperCase(Locale.ROOT);
        List<String> skills = parseSkills(q);
        int safeLimit = Math.min(Math.max(limit, 1), 50);

        String cacheKey = "search:" + safeTarget + ":" + safeMode + ":" + String.join(",", skills)
                + ":loc=" + nullToEmpty(location)
                + ":exp=" + expMin + "-" + expMax
                + ":limit=" + safeLimit;

        var cached = algorithmIndexService.getSearchCache().get(cacheKey);
        if (cached.isPresent() && cached.get() instanceof SearchResponse hit) {
            return SearchResponse.builder()
                    .query(hit.getQuery())
                    .mode(hit.getMode())
                    .target(hit.getTarget())
                    .cacheHit(true)
                    .resultCount(hit.getResultCount())
                    .results(hit.getResults())
                    .build();
        }

        Set<Long> ids;
        if (skills.isEmpty()) {
            ids = Set.of();
        } else if ("AND".equals(safeMode)) {
            ids = "RESUME".equals(safeTarget)
                    ? algorithmIndexService.getResumeSkillIndex().intersect(skills)
                    : algorithmIndexService.getJobSkillIndex().intersect(skills);
        } else {
            ids = "RESUME".equals(safeTarget)
                    ? algorithmIndexService.getResumeSkillIndex().union(skills)
                    : algorithmIndexService.getJobSkillIndex().union(skills);
        }

        List<SearchHitResponse> results = new ArrayList<>();
        if ("RESUME".equals(safeTarget)) {
            for (Long id : ids) {
                resumeRepository.findByIdWithSkills(id).ifPresent(resume -> {
                    if (matchesFilters(resume.getLocation(), resume.getExperienceYears(), location, expMin, expMax)) {
                        results.add(SearchHitResponse.builder()
                                .id(resume.getId())
                                .title(resume.getTitle())
                                .location(resume.getLocation())
                                .experience(resume.getExperienceYears())
                                .skills(skillNames(resume.getSkills()))
                                .build());
                    }
                });
            }
        } else {
            for (Long id : ids) {
                jobDescriptionRepository.findByIdWithSkills(id).ifPresent(job -> {
                    if (matchesFilters(job.getLocation(), job.getExperienceRequired(), location, expMin, expMax)) {
                        results.add(SearchHitResponse.builder()
                                .id(job.getId())
                                .title(job.getTitle())
                                .location(job.getLocation())
                                .experience(job.getExperienceRequired())
                                .skills(skillNames(job.getSkills()))
                                .build());
                    }
                });
            }
        }

        List<SearchHitResponse> limited = results.stream().limit(safeLimit).toList();

        saveHistory(q, safeTarget, skills, location, expMin, expMax, limited.size());

        SearchResponse response = SearchResponse.builder()
                .query(q)
                .mode(safeMode)
                .target(safeTarget)
                .cacheHit(false)
                .resultCount(limited.size())
                .results(limited)
                .build();

        algorithmIndexService.getSearchCache().put(cacheKey, response);
        return response;
    }

    @Transactional(readOnly = true)
    public PageResponse<Map<String, Object>> history(int page, int size) {
        Long userId = SecurityUtils.currentUserId();
        Page<SearchHistory> result = searchHistoryRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(page, size)
        );

        List<Map<String, Object>> content = result.getContent().stream()
                .map(h -> {
                    Map<String, Object> row = new HashMap<>();
                    row.put("id", h.getId());
                    row.put("queryType", h.getQueryType());
                    row.put("queryText", h.getQueryText());
                    row.put("filtersJson", h.getFiltersJson());
                    row.put("resultCount", h.getResultCount());
                    row.put("createdAt", h.getCreatedAt());
                    return row;
                })
                .toList();

        return PageResponse.<Map<String, Object>>builder()
                .content(content)
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .build();
    }

    private void saveHistory(
            String q,
            String target,
            List<String> skills,
            String location,
            Integer expMin,
            Integer expMax,
            int resultCount
    ) {
        Long userId = SecurityUtils.currentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Map<String, Object> filters = new HashMap<>();
        filters.put("target", target);
        filters.put("skills", skills);
        filters.put("location", location);
        filters.put("expMin", expMin);
        filters.put("expMax", expMax);

        String filtersJson;
        try {
            filtersJson = objectMapper.writeValueAsString(filters);
        } catch (JsonProcessingException e) {
            filtersJson = "{}";
        }

        searchHistoryRepository.save(SearchHistory.builder()
                .user(user)
                .queryType(SearchQueryType.SKILL)
                .queryText(q == null ? "" : q)
                .filtersJson(filtersJson)
                .resultCount(resultCount)
                .build());
    }

    private List<String> parseSkills(String q) {
        if (q == null || q.isBlank()) {
            return List.of();
        }
        return Arrays.stream(q.split("[,|]"))
                .map(skillNormalizer::normalize)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();
    }

    private boolean matchesFilters(
            String docLocation,
            Integer docExp,
            String location,
            Integer expMin,
            Integer expMax
    ) {
        if (location != null && !location.isBlank()) {
            if (docLocation == null || !docLocation.toLowerCase(Locale.ROOT)
                    .contains(location.toLowerCase(Locale.ROOT).trim())) {
                return false;
            }
        }
        if (expMin != null && (docExp == null || docExp < expMin)) {
            return false;
        }
        if (expMax != null && (docExp == null || docExp > expMax)) {
            return false;
        }
        return true;
    }

    private List<String> skillNames(Set<Skill> skills) {
        if (skills == null) {
            return List.of();
        }
        return skills.stream().map(Skill::getName).sorted().collect(Collectors.toList());
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
