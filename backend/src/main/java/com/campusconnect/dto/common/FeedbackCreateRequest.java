package com.campusconnect.dto.common;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FeedbackCreateRequest(
        @NotBlank(message = "Subject is required")
        @Size(max = 160)
        String subject,
        @Size(max = 60)
        String category,
        @NotBlank(message = "Feedback message is required")
        @Size(max = 4000)
        String message
) {}
