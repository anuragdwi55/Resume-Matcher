package com.jobmatch.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.matching")
public class MatchingProperties {

    private int defaultTopK = 10;
    private int relatedSkillDepth = 2;
}
