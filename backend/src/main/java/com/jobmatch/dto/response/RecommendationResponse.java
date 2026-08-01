package com.jobmatch.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class RecommendationResponse {

    private Long sourceId;
    private String sourceType;
    private int topK;
    private boolean cacheHit;
    private int candidateCount;
    private String strategy;
    private List<RankedMatchResponse> results;
}
