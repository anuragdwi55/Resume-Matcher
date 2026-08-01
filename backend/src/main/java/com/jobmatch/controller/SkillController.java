package com.jobmatch.controller;

import com.jobmatch.dto.response.SkillResponse;
import com.jobmatch.service.matching.MatchingService;
import com.jobmatch.service.skill.SkillCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/skills")
@RequiredArgsConstructor
public class SkillController {

    private final SkillCatalogService skillCatalogService;
    private final MatchingService matchingService;

    @GetMapping
    public ResponseEntity<List<SkillResponse>> list() {
        List<SkillResponse> skills = skillCatalogService.listAll().stream()
                .map(s -> SkillResponse.builder()
                        .id(s.getId())
                        .name(s.getName())
                        .category(s.getCategory())
                        .build())
                .toList();
        return ResponseEntity.ok(skills);
    }

    /**
     * BFS-related skills from the curated skill graph.
     * Example: GET /api/skills/java/related?depth=2
     */
    @GetMapping("/{skillName}/related")
    public ResponseEntity<Map<String, Object>> related(
            @PathVariable String skillName,
            @RequestParam(required = false) Integer depth
    ) {
        List<String> related = matchingService.relatedSkills(skillName, depth);
        return ResponseEntity.ok(Map.of(
                "skill", skillName,
                "depth", depth == null ? 2 : depth,
                "related", related
        ));
    }
}
