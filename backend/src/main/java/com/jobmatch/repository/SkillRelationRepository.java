package com.jobmatch.repository;

import com.jobmatch.entity.SkillRelation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SkillRelationRepository extends JpaRepository<SkillRelation, Long> {

    @Query("""
            select r from SkillRelation r
            join fetch r.skill
            join fetch r.relatedSkill
            """)
    List<SkillRelation> findAllWithSkills();
}
