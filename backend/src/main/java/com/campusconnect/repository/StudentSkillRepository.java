package com.campusconnect.repository;

import com.campusconnect.entity.StudentSkill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentSkillRepository extends JpaRepository<StudentSkill, Long> {
    List<StudentSkill> findByStudentProfileIdOrderByCreatedAtDesc(Long studentProfileId);
    Optional<StudentSkill> findByStudentProfileIdAndSkillId(Long studentProfileId, Long skillId);
}
