package com.jobmatch.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class ResumeRequest {

    @NotBlank
    @Size(max = 200)
    private String title;

    @NotBlank
    @Size(max = 100_000)
    private String rawText;

    private Integer experienceYears;

    @Size(max = 120)
    private String location;

    /** Optional explicit skills; otherwise parsed from rawText against catalog. */
    private List<String> skills = new ArrayList<>();
}
