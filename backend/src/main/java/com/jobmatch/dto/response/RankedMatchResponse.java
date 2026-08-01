package com.jobmatch.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class RankedMatchResponse {

    private Long id;
    private String title;
    private double jaccardScore;
    private List<String> matchedSkills;
    private List<String> missingSkills;
    private List<String> relatedSkills;
    private String explanation;
}
