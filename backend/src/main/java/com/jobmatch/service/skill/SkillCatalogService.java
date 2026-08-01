package com.jobmatch.service.skill;

import com.jobmatch.entity.Skill;
import com.jobmatch.entity.SkillAlias;
import com.jobmatch.repository.SkillAliasRepository;
import com.jobmatch.repository.SkillRepository;
import com.jobmatch.util.SkillNormalizer;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory skill dictionary for O(1) alias/name resolution.
 * Reloaded at startup and after catalog mutations.
 *
 * Interview note:
 * Brute force: SQL LIKE on every token
 * Optimized: HashMap name/alias → Skill (O(1) average)
 * Tradeoff: must refresh map when catalog changes
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SkillCatalogService {

    private final SkillRepository skillRepository;
    private final SkillAliasRepository skillAliasRepository;
    private final SkillNormalizer skillNormalizer;

    /** normalized term → skill id */
    private final Map<String, Long> termToSkillId = new ConcurrentHashMap<>();
    private final Map<Long, Skill> skillsById = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        reload();
    }

    @Transactional(readOnly = true)
    public synchronized void reload() {
        termToSkillId.clear();
        skillsById.clear();

        List<Skill> skills = skillRepository.findAll();
        for (Skill skill : skills) {
            skillsById.put(skill.getId(), skill);
            termToSkillId.put(skillNormalizer.normalize(skill.getName()), skill.getId());
        }

        for (SkillAlias alias : skillAliasRepository.findAllWithSkill()) {
            termToSkillId.put(
                    skillNormalizer.normalize(alias.getAlias()),
                    alias.getSkill().getId()
            );
        }

        log.info("Skill catalog loaded: {} skills, {} lookup terms",
                skillsById.size(), termToSkillId.size());
    }

    public Collection<String> allLookupTerms() {
        return termToSkillId.keySet();
    }

    public Optional<Skill> resolveTerm(String rawTerm) {
        String normalized = skillNormalizer.normalize(rawTerm);
        Long id = termToSkillId.get(normalized);
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(skillsById.get(id));
    }

    /**
     * Resolve known skill/alias, or create a new catalog entry for explicit user-provided skills.
     */
    @Transactional
    public Optional<Skill> resolveOrCreate(String rawTerm) {
        String normalized = skillNormalizer.normalize(rawTerm);
        if (normalized.isEmpty()) {
            return Optional.empty();
        }

        Optional<Skill> existing = resolveTerm(normalized);
        if (existing.isPresent()) {
            return existing;
        }

        Skill created = skillRepository.save(Skill.builder()
                .name(normalized)
                .category("custom")
                .build());

        skillsById.put(created.getId(), created);
        termToSkillId.put(normalized, created.getId());
        return Optional.of(created);
    }

    @Transactional(readOnly = true)
    public List<Skill> listAll() {
        return skillRepository.findAll();
    }

    public Optional<Skill> findById(Long id) {
        return Optional.ofNullable(skillsById.get(id))
                .or(() -> skillRepository.findById(id));
    }
}
