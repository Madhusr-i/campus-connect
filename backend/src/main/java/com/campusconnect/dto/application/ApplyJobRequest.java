package com.campusconnect.dto.application;

import jakarta.validation.constraints.Size;

public record ApplyJobRequest(
        Long resumeId,
        @Size(max = 2000, message = "Cover note must be at most 2000 characters")
        String coverNote
) {}
