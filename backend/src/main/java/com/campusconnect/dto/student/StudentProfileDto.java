package com.campusconnect.dto.student;

import java.math.BigDecimal;
import java.util.List;

public record StudentProfileDto(
        Long id,
        Long userId,
        String firstName,
        String lastName,
        String username,
        String email,
        String phone,
        String bio,
        String collegeName,
        String degree,
        String branch,
        Integer graduationYear,
        BigDecimal cgpa,
        boolean hasExperience,
        BigDecimal yearsOfExperience,
        String previousJobTitle,
        String previousCompany,
        String experienceSummary,
        String linkedinUrl,
        String githubUrl,
        String portfolioUrl,
        String photoUrl,
        int profileCompletion,
        int placementReadinessScore,
        int resumeScore,
        ReadinessBreakdownDto readiness,
        List<StudentSkillDto> skills,
        List<CertificateDto> certificates,
        List<ResumeDto> resumes
) {}
