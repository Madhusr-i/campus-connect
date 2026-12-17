package com.campusconnect.dto.admin;

import com.campusconnect.enums.JobApprovalStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ModerateJobRequest(
        @NotNull(message = "Approval status is required")
        JobApprovalStatus status,
        @Size(max = 500)
        String remarks
) {}
