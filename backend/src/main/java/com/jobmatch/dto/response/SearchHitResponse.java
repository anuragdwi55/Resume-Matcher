package com.jobmatch.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class SearchHitResponse {

    private Long id;
    private String title;
    private String location;
    private Integer experience;
    private List<String> skills;
}
