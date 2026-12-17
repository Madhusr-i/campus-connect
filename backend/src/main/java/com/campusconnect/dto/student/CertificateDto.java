package com.campusconnect.dto.student;

import java.time.Instant;
import java.time.LocalDate;

public record CertificateDto(
        Long id,
        String title,
        String issuingOrganization,
        LocalDate issueDate,
        String credentialId,
        String credentialUrl,
        boolean hasFile,
        String fileName,
        String downloadUrl,
        Instant createdAt
) {}
