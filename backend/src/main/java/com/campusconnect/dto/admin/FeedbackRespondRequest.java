package com.campusconnect.dto.admin;

import com.campusconnect.enums.FeedbackStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FeedbackRespondRequest(
        @NotNull(message = "Feedback status is required")
        FeedbackStatus status,
        @NotBlank(message = "Response message is required")
        @Size(max = 3000)
        String adminResponse
) {}
