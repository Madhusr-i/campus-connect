package com.campusconnect.dto.application;

import com.campusconnect.enums.ApplicationStatus;
import java.time.Instant;
import java.util.List;

public record JobApplicationDto(
        Long id,
        Long jobId,
        String jobTitle,
        String roleName,
        String location,
        String salaryPackage,
        Long companyId,
        String companyName,
        String companyLogoUrl,
        Long studentProfileId,
        String studentName,
        String studentEmail,
        ApplicationStatus status,
        int matchPercentage,
        String matchExplanation,
        String coverNote,
        String recruiterNotes,
        Long resumeId,
        String resumeFileName,
        String resumeDownloadUrl,
        Instant appliedAt,
        Instant updatedAt,
        List<ApplicationTimelineItemDto> timeline
) {}
