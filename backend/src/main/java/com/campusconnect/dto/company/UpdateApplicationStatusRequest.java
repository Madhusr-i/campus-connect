package com.campusconnect.dto.company;

import com.campusconnect.enums.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateApplicationStatusRequest(
        @NotNull(message = "Status is required")
        ApplicationStatus status,
        @Size(max = 500)
        String remarks,
        @Size(max = 2000)
        String recruiterNotes
) {}
