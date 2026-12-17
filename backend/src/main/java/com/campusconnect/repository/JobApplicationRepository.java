package com.campusconnect.repository;

import com.campusconnect.entity.JobApplication;
import com.campusconnect.enums.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {
    boolean existsByJobIdAndStudentProfileId(Long jobId, Long studentProfileId);
    Optional<JobApplication> findByJobIdAndStudentProfileId(Long jobId, Long studentProfileId);
    List<JobApplication> findByStudentProfileIdOrderByAppliedAtDesc(Long studentProfileId);
    List<JobApplication> findByJobIdOrderByAppliedAtDesc(Long jobId);
    List<JobApplication> findByJobCompanyProfileIdOrderByAppliedAtDesc(Long companyProfileId);
    List<JobApplication> findAllByOrderByAppliedAtDesc();
    long countByStatus(ApplicationStatus status);
    long countByJobId(Long jobId);
}
