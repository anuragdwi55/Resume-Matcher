package com.jobmatch.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI jobMatchOpenApi() {
        final String schemeName = "bearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("Job Match / Resume Matcher API")
                        .description("""
                                Skill-based resume–job matching with classic algorithms \
                                (Jaccard, Trie, inverted index, Top-K heap, BFS, Caffeine cache).

                                **Demo login (seeded):** `demo@jobmatch.local` / `password123`

                                **Smoke path:** login → Authorize → GET /api/resumes → GET /api/jobs \
                                → POST /api/match → POST /api/match/recommend-jobs → GET /api/dashboard
                                """)
                        .version("v1")
                        .contact(new Contact().name("Job Match Portfolio Project")))
                .servers(List.of(new Server().url("http://localhost:8081").description("Local")))
                .addSecurityItem(new SecurityRequirement().addList(schemeName))
                .components(new Components()
                        .addSecuritySchemes(schemeName, new SecurityScheme()
                                .name(schemeName)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
