package com.campusconnect.dto.company;

import com.campusconnect.enums.VerificationStatus;
import java.time.Instant;

public record CompanyProfileDto(
        Long id,
        Long userId,
        String companyName,
        String industry,
        String description,
        String website,
        String location,
        String contactEmail,
        String contactPhone,
        String logoUrl,
        VerificationStatus verificationStatus,
        String verificationNotes,
        Instant verifiedAt,
        long followerCount,
        boolean following,
        long openJobsCount,
        Instant createdAt
) {}
