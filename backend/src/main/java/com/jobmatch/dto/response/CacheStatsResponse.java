package com.jobmatch.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CacheStatsResponse {

    private String name;
    private long hits;
    private long misses;
    private long size;
    private double hitRate;
}
