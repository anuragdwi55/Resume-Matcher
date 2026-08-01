package com.jobmatch.repository;

import com.jobmatch.entity.Resume;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {

    @EntityGraph(attributePaths = "skills")
    Page<Resume> findByUserId(Long userId, Pageable pageable);

    @Query("""
            select r from Resume r
            left join fetch r.skills
            where r.id = :id
            """)
    Optional<Resume> findByIdWithSkills(@Param("id") Long id);

    @Query("""
            select r from Resume r
            left join fetch r.skills
            where r.user.id = :userId and r.id = :id
            """)
    Optional<Resume> findByUserIdAndIdWithSkills(@Param("userId") Long userId, @Param("id") Long id);

    boolean existsByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);
}
