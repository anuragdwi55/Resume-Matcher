package com.jobmatch.repository;

import com.jobmatch.entity.MatchResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MatchResultRepository extends JpaRepository<MatchResult, Long> {

    @EntityGraph(attributePaths = {"resume", "job"})
    Page<MatchResult> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
}
