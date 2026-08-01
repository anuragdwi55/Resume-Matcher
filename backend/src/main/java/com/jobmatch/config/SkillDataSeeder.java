package com.jobmatch.config;

import com.jobmatch.entity.Skill;
import com.jobmatch.entity.SkillAlias;
import com.jobmatch.entity.SkillRelation;
import com.jobmatch.repository.SkillAliasRepository;
import com.jobmatch.repository.SkillRelationRepository;
import com.jobmatch.repository.SkillRepository;
import com.jobmatch.service.skill.SkillCatalogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Seeds a practical skill catalog so text/PDF parsing works on first boot.
 * Idempotent: skips if skills already exist.
 */
@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class SkillDataSeeder implements ApplicationRunner {

    private final SkillRepository skillRepository;
    private final SkillAliasRepository skillAliasRepository;
    private final SkillRelationRepository skillRelationRepository;
    private final SkillCatalogService skillCatalogService;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (skillRepository.count() > 0) {
            log.info("Skill catalog already seeded ({} skills)", skillRepository.count());
            skillCatalogService.reload();
            return;
        }

        Map<String, Skill> byName = new HashMap<>();

        record SeedSkill(String name, String category) {}
        List<SeedSkill> skills = List.of(
                new SeedSkill("java", "language"),
                new SeedSkill("javascript", "language"),
                new SeedSkill("typescript", "language"),
                new SeedSkill("python", "language"),
                new SeedSkill("sql", "language"),
                new SeedSkill("spring boot", "framework"),
                new SeedSkill("spring security", "framework"),
                new SeedSkill("hibernate", "framework"),
                new SeedSkill("react", "frontend"),
                new SeedSkill("html", "frontend"),
                new SeedSkill("css", "frontend"),
                new SeedSkill("tailwind css", "frontend"),
                new SeedSkill("node.js", "backend"),
                new SeedSkill("rest api", "backend"),
                new SeedSkill("microservices", "architecture"),
                new SeedSkill("docker", "devops"),
                new SeedSkill("kubernetes", "devops"),
                new SeedSkill("aws", "cloud"),
                new SeedSkill("postgresql", "database"),
                new SeedSkill("mysql", "database"),
                new SeedSkill("mongodb", "database"),
                new SeedSkill("redis", "database"),
                new SeedSkill("kafka", "messaging"),
                new SeedSkill("git", "tooling"),
                new SeedSkill("maven", "tooling"),
                new SeedSkill("junit", "testing"),
                new SeedSkill("mockito", "testing"),
                new SeedSkill("data structures", "cs"),
                new SeedSkill("algorithms", "cs"),
                new SeedSkill("system design", "cs")
        );

        for (SeedSkill seed : skills) {
            Skill skill = skillRepository.save(Skill.builder()
                    .name(seed.name())
                    .category(seed.category())
                    .build());
            byName.put(seed.name(), skill);
        }

        record Alias(String alias, String skill) {}
        List<Alias> aliases = List.of(
                new Alias("js", "javascript"),
                new Alias("ts", "typescript"),
                new Alias("spring", "spring boot"),
                new Alias("springboot", "spring boot"),
                new Alias("postgres", "postgresql"),
                new Alias("k8s", "kubernetes"),
                new Alias("nodejs", "node.js"),
                new Alias("node", "node.js"),
                new Alias("rest", "rest api"),
                new Alias("dsa", "data structures"),
                new Alias("tailwind", "tailwind css")
        );

        for (Alias alias : aliases) {
            Skill skill = byName.get(alias.skill());
            if (skill != null) {
                skillAliasRepository.save(SkillAlias.builder()
                        .alias(alias.alias())
                        .skill(skill)
                        .build());
            }
        }

        // Undirected-ish graph: store one direction; BFS service will treat as bidirectional
        record Edge(String a, String b) {}
        List<Edge> edges = List.of(
                new Edge("java", "spring boot"),
                new Edge("java", "hibernate"),
                new Edge("java", "junit"),
                new Edge("java", "maven"),
                new Edge("spring boot", "spring security"),
                new Edge("spring boot", "hibernate"),
                new Edge("spring boot", "rest api"),
                new Edge("javascript", "typescript"),
                new Edge("javascript", "react"),
                new Edge("javascript", "node.js"),
                new Edge("react", "html"),
                new Edge("react", "css"),
                new Edge("react", "tailwind css"),
                new Edge("postgresql", "sql"),
                new Edge("mysql", "sql"),
                new Edge("docker", "kubernetes"),
                new Edge("docker", "aws"),
                new Edge("kubernetes", "aws"),
                new Edge("redis", "kafka"),
                new Edge("data structures", "algorithms"),
                new Edge("algorithms", "system design"),
                new Edge("microservices", "kafka"),
                new Edge("microservices", "docker")
        );

        for (Edge edge : edges) {
            Skill a = byName.get(edge.a());
            Skill b = byName.get(edge.b());
            if (a != null && b != null) {
                skillRelationRepository.save(SkillRelation.builder()
                        .skill(a)
                        .relatedSkill(b)
                        .weight(1.0)
                        .build());
            }
        }

        skillCatalogService.reload();
        log.info("Seeded {} skills, {} aliases, {} relations",
                byName.size(), aliases.size(), edges.size());
    }
}
