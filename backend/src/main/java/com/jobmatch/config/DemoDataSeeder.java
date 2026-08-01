package com.jobmatch.config;

import com.jobmatch.algorithm.AlgorithmIndexService;
import com.jobmatch.entity.JobDescription;
import com.jobmatch.entity.Resume;
import com.jobmatch.entity.Skill;
import com.jobmatch.entity.SourceType;
import com.jobmatch.entity.User;
import com.jobmatch.repository.JobDescriptionRepository;
import com.jobmatch.repository.ResumeRepository;
import com.jobmatch.repository.UserRepository;
import com.jobmatch.util.TextSkillParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Seeds a demo user, sample resume, and public job descriptions for Swagger smoke tests.
 * Idempotent: skips when demo jobs already exist.
 *
 * Demo login (local only):
 *   email: demo@jobmatch.local
 *   password: password123
 */
@Component
@Order(5)
@RequiredArgsConstructor
@Slf4j
public class DemoDataSeeder implements ApplicationRunner {

    public static final String DEMO_EMAIL = "demo@jobmatch.local";

    private final UserRepository userRepository;
    private final ResumeRepository resumeRepository;
    private final JobDescriptionRepository jobDescriptionRepository;
    private final PasswordEncoder passwordEncoder;
    private final TextSkillParser textSkillParser;
    private final AlgorithmIndexService algorithmIndexService;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (jobDescriptionRepository.count() > 0) {
            log.info("Demo jobs already present ({}), skipping demo seed", jobDescriptionRepository.count());
            return;
        }

        User demo = userRepository.findByEmailIgnoreCase(DEMO_EMAIL).orElseGet(this::createDemoUser);

        if (resumeRepository.findByUserId(demo.getId(),
                org.springframework.data.domain.PageRequest.of(0, 1)).isEmpty()) {
            createDemoResume(demo);
        }

        seedJobs();
        log.info("Demo data seeded for {} — use password123 to login", DEMO_EMAIL);
    }

    private User createDemoUser() {
        User user = User.builder()
                .email(DEMO_EMAIL)
                .fullName("Demo Candidate")
                .passwordHash(passwordEncoder.encode("password123"))
                .build();
        return userRepository.save(user);
    }

    private void createDemoResume(User demo) {
        String rawText = """
                Demo Candidate — Java Backend Engineer (1 year)
                Location: Bengaluru

                Skills: Java, Spring Boot, Spring Security, Hibernate, PostgreSQL, SQL,
                REST API, Docker, Git, Maven, JUnit, Mockito, Data Structures, Algorithms.

                Experience building REST APIs with Spring Boot and JWT authentication.
                Comfortable with relational databases and writing unit tests.
                """;

        Set<Skill> skills = textSkillParser.extractSkills(rawText);
        Resume resume = Resume.builder()
                .user(demo)
                .title("Java Backend Engineer")
                .rawText(rawText.trim())
                .experienceYears(1)
                .location("Bengaluru")
                .parsedSummary("Detected skills: " + skills.stream().map(Skill::getName).sorted()
                        .reduce((a, b) -> a + ", " + b).orElse("none"))
                .sourceType(SourceType.TEXT)
                .skills(new HashSet<>(skills))
                .build();

        Resume saved = resumeRepository.save(resume);
        algorithmIndexService.indexResume(saved);
        log.info("Seeded demo resume id={} with {} skills", saved.getId(), skills.size());
    }

    private void seedJobs() {
        record SeedJob(String title, String company, String location, int exp, String text) {}

        List<SeedJob> jobs = List.of(
                new SeedJob(
                        "Junior Java Backend Developer",
                        "Acme Tech",
                        "Bengaluru",
                        1,
                        """
                        We need a Junior Java Backend Developer.
                        Required: Java, Spring Boot, REST API, SQL, PostgreSQL, Git, JUnit.
                        Nice to have: Docker, Maven, Hibernate.
                        """
                ),
                new SeedJob(
                        "Java Microservices Engineer",
                        "CloudNova",
                        "Hyderabad",
                        2,
                        """
                        Build microservices with Java and Spring Boot.
                        Must have: Java, Spring Boot, Microservices, Kafka, Docker, AWS, REST API.
                        Plus: Kubernetes, Redis, System Design.
                        """
                ),
                new SeedJob(
                        "Full Stack JavaScript Engineer",
                        "PixelWorks",
                        "Remote",
                        2,
                        """
                        Looking for JavaScript / TypeScript full stack skills.
                        Required: JavaScript, TypeScript, React, Node.js, HTML, CSS, REST API.
                        Bonus: Tailwind CSS, MongoDB.
                        """
                ),
                new SeedJob(
                        "Platform Engineer",
                        "InfraLabs",
                        "Pune",
                        3,
                        """
                        Platform role focused on containers and cloud.
                        Skills: Docker, Kubernetes, AWS, Linux basics, Git, CI concepts.
                        Java or Python exposure is a plus. System Design expected.
                        """
                ),
                new SeedJob(
                        "Backend Engineer — Data Heavy",
                        "DataPulse",
                        "Bengaluru",
                        2,
                        """
                        Backend engineer working close to data pipelines.
                        Required: Java, Spring Boot, PostgreSQL, Kafka, Redis, SQL.
                        Algorithms and Data Structures interviews included.
                        """
                ),
                new SeedJob(
                        "React Frontend Developer",
                        "UIForge",
                        "Mumbai",
                        1,
                        """
                        Frontend focused role.
                        Required: JavaScript, React, HTML, CSS, Tailwind CSS, Git.
                        Nice: TypeScript, REST API integration experience.
                        """
                )
        );

        for (SeedJob seed : jobs) {
            Set<Skill> skills = textSkillParser.extractSkills(seed.text());
            JobDescription job = JobDescription.builder()
                    .user(null) // public seeded job
                    .title(seed.title())
                    .company(seed.company())
                    .location(seed.location())
                    .experienceRequired(seed.exp())
                    .rawText(seed.text().trim())
                    .sourceType(SourceType.TEXT)
                    .skills(new HashSet<>(skills))
                    .build();
            JobDescription saved = jobDescriptionRepository.save(job);
            algorithmIndexService.indexJob(saved);
            log.info("Seeded job id={} title='{}' skills={}", saved.getId(), saved.getTitle(), skills.size());
        }
    }
}
