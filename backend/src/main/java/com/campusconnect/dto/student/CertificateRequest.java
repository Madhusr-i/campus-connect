package com.campusconnect.dto.student;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CertificateRequest(
        @NotBlank(message = "Certificate title is required")
        @Size(max = 150)
        String title,
        @NotBlank(message = "Issuing organization is required")
        @Size(max = 150)
        String issuingOrganization,
        LocalDate issueDate,
        @Size(max = 120)
        String credentialId,
        @Size(max = 255)
        String credentialUrl
) {}
