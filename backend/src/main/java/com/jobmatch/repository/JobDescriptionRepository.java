package com.jobmatch.repository;

import com.jobmatch.entity.JobDescription;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface JobDescriptionRepository extends JpaRepository<JobDescription, Long> {

    @EntityGraph(attributePaths = "skills")
    Page<JobDescription> findByUserId(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = {"skills", "user"})
    Page<JobDescription> findAll(Pageable pageable);

    @Query("""
            select j from JobDescription j
            left join fetch j.skills
            left join fetch j.user
            where j.id = :id
            """)
    Optional<JobDescription> findByIdWithSkills(@Param("id") Long id);

    @Query("""
            select j from JobDescription j
            left join fetch j.skills
            left join fetch j.user
            where j.user.id = :userId and j.id = :id
            """)
    Optional<JobDescription> findByUserIdAndIdWithSkills(@Param("userId") Long userId, @Param("id") Long id);

    boolean existsByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);

    @Query("""
            select distinct j from JobDescription j
            left join fetch j.skills
            """)
    List<JobDescription> findAllWithSkills();

    Page<JobDescription> findByTitleContainingIgnoreCase(String title, Pageable pageable);

    Page<JobDescription> findByLocationContainingIgnoreCase(String location, Pageable pageable);
}
