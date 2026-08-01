package com.jobmatch.algorithm;

import com.jobmatch.entity.JobDescription;
import com.jobmatch.entity.Resume;
import com.jobmatch.entity.Skill;
import com.jobmatch.entity.SkillRelation;
import com.jobmatch.repository.JobDescriptionRepository;
import com.jobmatch.repository.ResumeRepository;
import com.jobmatch.repository.SkillRelationRepository;
import com.jobmatch.repository.SkillRepository;
import com.jobmatch.service.skill.SkillCatalogService;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Owns in-memory algorithm structures and rebuilds them from the database.
 * Controllers/services in Step 5 call into these structures — they stay pure.
 */
@Service
@Order(2)
@RequiredArgsConstructor
@Slf4j
public class AlgorithmIndexService {

    private final SkillRepository skillRepository;
    private final SkillRelationRepository skillRelationRepository;
    private final ResumeRepository resumeRepository;
    private final JobDescriptionRepository jobDescriptionRepository;
    private final SkillCatalogService skillCatalogService;

    @Getter
    private final SkillTrie skillTrie = new SkillTrie();

    @Getter
    private final SkillTrie titleTrie = new SkillTrie();

    @Getter
    private final InvertedIndex jobSkillIndex = new InvertedIndex();

    @Getter
    private final InvertedIndex resumeSkillIndex = new InvertedIndex();

    @Getter
    private final SkillGraph skillGraph = new SkillGraph();

    @Getter
    private final MatchCache<Object> matchCache =
            new MatchCache<>("match", 1_000, Duration.ofMinutes(10));

    @Getter
    private final MatchCache<Object> searchCache =
            new MatchCache<>("search", 500, Duration.ofMinutes(10));

    @PostConstruct
    public void initEmpty() {
        // Full rebuild runs after DB seed via rebuildAll(); PostConstruct may race seeder.
        log.info("AlgorithmIndexService initialized (awaiting rebuild)");
    }

    @Transactional(readOnly = true)
    public synchronized void rebuildAll() {
        skillCatalogService.reload();

        skillTrie.clear();
        titleTrie.clear();
        jobSkillIndex.clear();
        resumeSkillIndex.clear();
        skillGraph.clear();
        matchCache.invalidateAll();
        searchCache.invalidateAll();

        // Trie: skills + aliases
        skillTrie.insertAll(skillCatalogService.allLookupTerms());

        // Graph nodes + edges
        skillRepository.findAll().forEach(s -> skillGraph.addNode(s.getName()));
        List<SkillRelation> relations = skillRelationRepository.findAllWithSkills();
        for (SkillRelation relation : relations) {
            skillGraph.addEdge(relation.getSkill().getName(), relation.getRelatedSkill().getName());
        }

        // Resume inverted index + titles
        List<Resume> resumes = resumeRepository.findAll();
        for (Resume resume : resumes) {
            // Ensure skills loaded — may be lazy; use id fetch if needed
            Resume withSkills = resumeRepository.findByIdWithSkills(resume.getId()).orElse(resume);
            indexResume(withSkills);
        }

        // Job inverted index + titles
        List<JobDescription> jobs = jobDescriptionRepository.findAllWithSkills();
        for (JobDescription job : jobs) {
            indexJob(job);
        }

        log.info(
                "Algorithm indexes rebuilt: skillsTrieTerms≈{}, jobSkills={}, resumeDocs indexed, graphNodes={}",
                skillCatalogService.allLookupTerms().size(),
                jobSkillIndex.skillCount(),
                skillGraph.nodeCount()
        );
    }

    public synchronized void indexResume(Resume resume) {
        if (resume == null || resume.getId() == null) {
            return;
        }
        Set<String> skills = skillNames(resume.getSkills());
        resumeSkillIndex.replaceDocument(resume.getId(), skills);
        if (resume.getTitle() != null) {
            titleTrie.insert(resume.getTitle());
        }
        matchCache.invalidateAll();
        searchCache.invalidateAll();
    }

    public synchronized void removeResume(Long resumeId) {
        resumeSkillIndex.removeDocument(resumeId);
        matchCache.invalidateAll();
        searchCache.invalidateAll();
    }

    public synchronized void indexJob(JobDescription job) {
        if (job == null || job.getId() == null) {
            return;
        }
        Set<String> skills = skillNames(job.getSkills());
        jobSkillIndex.replaceDocument(job.getId(), skills);
        if (job.getTitle() != null) {
            titleTrie.insert(job.getTitle());
        }
        matchCache.invalidateAll();
        searchCache.invalidateAll();
    }

    public synchronized void removeJob(Long jobId) {
        jobSkillIndex.removeDocument(jobId);
        matchCache.invalidateAll();
        searchCache.invalidateAll();
    }

    public String matchCacheKey(Long resumeId, Long jobId) {
        return "match:" + resumeId + ":" + jobId;
    }

    public String recommendJobsCacheKey(Long resumeId, int k) {
        return "rec-jobs:" + resumeId + ":k=" + k;
    }

    public String recommendResumesCacheKey(Long jobId, int k) {
        return "rec-resumes:" + jobId + ":k=" + k;
    }

    private Set<String> skillNames(Set<Skill> skills) {
        if (skills == null) {
            return Set.of();
        }
        return skills.stream().map(Skill::getName).collect(Collectors.toSet());
    }
}
