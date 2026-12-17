package com.campusconnect.repository;

import com.campusconnect.entity.Skill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SkillRepository extends JpaRepository<Skill, Long> {
    Optional<Skill> findByNormalizedName(String normalizedName);
    List<Skill> findByNameContainingIgnoreCaseOrderByNameAsc(String query);
    List<Skill> findAllByOrderByNameAsc();
}
