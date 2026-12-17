package com.campusconnect.dto.company;

import com.campusconnect.enums.DriveType;
import com.campusconnect.enums.InterviewMode;
import com.campusconnect.enums.InterviewStatus;

import java.time.Instant;

public record InterviewScheduleDto(
        Long id,
        Long jobId,
        String jobTitle,
        Long applicationId,
        Long companyId,
        String companyName,
        Long studentProfileId,
        String studentName,
        String title,
        DriveType driveType,
        Instant scheduledAt,
        InterviewMode mode,
        String locationOrLink,
        String instructions,
        InterviewStatus status,
        Instant createdAt
) {}
