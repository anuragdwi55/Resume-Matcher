package com.jobmatch.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    /**
     * Base64-encoded secret for HS256. Must decode to at least 256 bits.
     */
    private String secret;

    /** Access token lifetime in milliseconds (default 24h). */
    private long expirationMs = 86_400_000L;
}
