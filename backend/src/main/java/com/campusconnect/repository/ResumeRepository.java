package com.campusconnect.repository;

import com.campusconnect.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {
    List<Resume> findByStudentProfileIdOrderByUploadedAtDesc(Long studentProfileId);
    Optional<Resume> findFirstByStudentProfileIdAndPrimaryTrueOrderByUploadedAtDesc(Long studentProfileId);
}
