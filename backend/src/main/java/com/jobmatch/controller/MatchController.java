package com.jobmatch.controller;

import com.jobmatch.dto.request.MatchRequest;
import com.jobmatch.dto.request.RecommendJobsRequest;
import com.jobmatch.dto.request.RecommendResumesRequest;
import com.jobmatch.dto.response.CacheStatsResponse;
import com.jobmatch.dto.response.MatchResponse;
import com.jobmatch.dto.response.PageResponse;
import com.jobmatch.dto.response.RecommendationResponse;
import com.jobmatch.service.matching.MatchingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/match")
@RequiredArgsConstructor
public class MatchController {

    private final MatchingService matchingService;

    @PostMapping
    public ResponseEntity<MatchResponse> match(@Valid @RequestBody MatchRequest request) {
        return ResponseEntity.ok(matchingService.match(request));
    }

    @PostMapping("/recommend-jobs")
    public ResponseEntity<RecommendationResponse> recommendJobs(
            @Valid @RequestBody RecommendJobsRequest request
    ) {
        return ResponseEntity.ok(matchingService.recommendJobs(request));
    }

    @PostMapping("/recommend-resumes")
    public ResponseEntity<RecommendationResponse> recommendResumes(
            @Valid @RequestBody RecommendResumesRequest request
    ) {
        return ResponseEntity.ok(matchingService.recommendResumes(request));
    }

    @GetMapping("/history")
    public ResponseEntity<PageResponse<MatchResponse>> history(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(matchingService.history(page, size));
    }

    @GetMapping("/cache-stats")
    public ResponseEntity<List<CacheStatsResponse>> cacheStats() {
        return ResponseEntity.ok(matchingService.cacheStats());
    }
}
