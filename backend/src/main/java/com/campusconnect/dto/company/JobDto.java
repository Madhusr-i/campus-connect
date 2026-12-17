package com.campusconnect.dto.company;

import com.campusconnect.dto.application.JobMatchResultDto;
import com.campusconnect.enums.JobApprovalStatus;
import com.campusconnect.enums.JobType;
import com.campusconnect.enums.VerificationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record JobDto(
        Long id,
        Long companyId,
        String companyName,
        String companyIndustry,
        String companyLocation,
        String companyLogoUrl,
        VerificationStatus companyVerificationStatus,
        String title,
        String roleName,
        String description,
        List<String> requiredSkills,
        String salaryPackage,
        String location,
        JobType jobType,
        String eligibilityCriteria,
        BigDecimal minCgpa,
        BigDecimal minExperienceYears,
        boolean experienceRequired,
        LocalDate applicationDeadline,
        int openingsCount,
        JobApprovalStatus approvalStatus,
        String adminRemarks,
        boolean active,
        long applicantCount,
        boolean bookmarked,
        boolean applied,
        JobMatchResultDto matchResult,
        Instant createdAt
) {}
