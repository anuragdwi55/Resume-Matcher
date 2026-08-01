package com.jobmatch.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class SkillCountResponse {
    private String skill;
    private long count;
}
