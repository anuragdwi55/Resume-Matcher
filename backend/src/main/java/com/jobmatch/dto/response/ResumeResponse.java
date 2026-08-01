package com.jobmatch.dto.response;

import com.jobmatch.entity.SourceType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
@Builder
public class ResumeResponse {

    private Long id;
    private String title;
    private String rawText;
    private Integer experienceYears;
    private String location;
    private String parsedSummary;
    private SourceType sourceType;
    private String sourceFilename;
    private List<String> skills;
    private Instant createdAt;
    private Instant updatedAt;
}
