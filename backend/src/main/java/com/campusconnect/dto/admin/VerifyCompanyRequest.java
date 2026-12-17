package com.campusconnect.dto.admin;

import com.campusconnect.enums.VerificationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VerifyCompanyRequest(
        @NotNull(message = "Verification status is required")
        VerificationStatus status,
        @Size(max = 500)
        String notes
) {}
