package com.jobmatch.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Persisted match outcome for history / dashboard.
 * Skill lists stored as JSON arrays (text) for simple interview-friendly persistence.
 */
@Entity
@Table(name = "match_results")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resume_id", nullable = false)
    private Resume resume;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private JobDescription job;

    @Column(name = "jaccard_score", nullable = false)
    private Double jaccardScore;

    @Column(name = "matched_skills", columnDefinition = "TEXT")
    private String matchedSkillsJson;

    @Column(name = "missing_skills", columnDefinition = "TEXT")
    private String missingSkillsJson;

    @Column(name = "related_skills", columnDefinition = "TEXT")
    private String relatedSkillsJson;

    /** Full coaching report JSON (keywords, weak phrases, rewrites, actions). */
    @Column(name = "coach_analysis", columnDefinition = "TEXT")
    private String coachAnalysisJson;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
