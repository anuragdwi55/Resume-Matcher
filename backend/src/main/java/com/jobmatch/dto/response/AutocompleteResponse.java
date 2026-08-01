package com.jobmatch.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class AutocompleteResponse {

    private String query;
    private String type;
    private List<String> suggestions;
}
