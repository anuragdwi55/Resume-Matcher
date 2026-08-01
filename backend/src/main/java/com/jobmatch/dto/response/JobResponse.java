package com.jobmatch.dto.response;

import com.jobmatch.entity.SourceType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
@Builder
public class JobResponse {

    private Long id;
    private String title;
    private String company;
    private String rawText;
    private String location;
    private Integer experienceRequired;
    private SourceType sourceType;
    private String sourceFilename;
    private List<String> skills;
    private Long ownerUserId;
    private Instant createdAt;
}
