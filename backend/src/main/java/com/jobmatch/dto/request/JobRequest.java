package com.jobmatch.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class JobRequest {

    @NotBlank
    @Size(max = 200)
    private String title;

    @Size(max = 150)
    private String company;

    @NotBlank
    @Size(max = 100_000)
    private String rawText;

    @Size(max = 120)
    private String location;

    private Integer experienceRequired;

    private List<String> skills = new ArrayList<>();
}
