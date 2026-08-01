package com.jobmatch.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class SearchResponse {

    private String query;
    private String mode;
    private String target;
    private boolean cacheHit;
    private int resultCount;
    private List<SearchHitResponse> results;
}
