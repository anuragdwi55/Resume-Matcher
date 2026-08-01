package com.jobmatch.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MatchRequest {

    @NotNull
    private Long resumeId;

    @NotNull
    private Long jobId;
}
