package com.jobmatch.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RecommendJobsRequest {

    @NotNull
    private Long resumeId;

    @Min(1)
    @Max(50)
    private Integer topK;
}
