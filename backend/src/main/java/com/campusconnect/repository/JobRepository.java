package com.campusconnect.repository;

import com.campusconnect.entity.Job;
import com.campusconnect.enums.JobApprovalStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findByCompanyProfileIdOrderByCreatedAtDesc(Long companyProfileId);

    List<Job> findByApprovalStatusAndActiveTrueOrderByCreatedAtDesc(JobApprovalStatus status);

    List<Job> findByApprovalStatusOrderByCreatedAtDesc(JobApprovalStatus status);

    List<Job> findAllByOrderByCreatedAtDesc();

    long countByApprovalStatus(JobApprovalStatus status);

    @Query("""
        SELECT j FROM Job j
        JOIN FETCH j.companyProfile c
        WHERE j.approvalStatus = com.campusconnect.enums.JobApprovalStatus.APPROVED
          AND j.active = true
          AND c.verificationStatus = com.campusconnect.enums.VerificationStatus.VERIFIED
          AND (:keyword IS NULL OR LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(j.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(j.roleName) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(c.companyName) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(j.requiredSkills) LIKE LOWER(CONCAT('%', :keyword, '%')))
          AND (:company IS NULL OR LOWER(c.companyName) LIKE LOWER(CONCAT('%', :company, '%')))
          AND (:role IS NULL OR LOWER(j.roleName) LIKE LOWER(CONCAT('%', :role, '%')))
          AND (:location IS NULL OR LOWER(j.location) LIKE LOWER(CONCAT('%', :location, '%')))
          AND (:skill IS NULL OR LOWER(j.requiredSkills) LIKE LOWER(CONCAT('%', :skill, '%')))
        ORDER BY j.createdAt DESC
    """)
    List<Job> searchApprovedJobs(
            @Param("keyword") String keyword,
            @Param("company") String company,
            @Param("role") String role,
            @Param("location") String location,
            @Param("skill") String skill
    );
}
