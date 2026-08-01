package com.jobmatch.repository;

import com.jobmatch.entity.SkillAlias;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SkillAliasRepository extends JpaRepository<SkillAlias, Long> {

    Optional<SkillAlias> findByAliasIgnoreCase(String alias);

    @Query("select a from SkillAlias a join fetch a.skill")
    List<SkillAlias> findAllWithSkill();
}
