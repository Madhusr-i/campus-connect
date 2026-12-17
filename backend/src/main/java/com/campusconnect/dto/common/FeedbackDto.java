package com.campusconnect.dto.common;

import com.campusconnect.enums.FeedbackStatus;
import com.campusconnect.enums.Role;
import java.time.Instant;

public record FeedbackDto(
        Long id,
        Long userId,
        String submitterName,
        String submitterEmail,
        Role submitterRole,
        String subject,
        String category,
        String message,
        FeedbackStatus status,
        String adminResponse,
        String respondedByName,
        Instant respondedAt,
        Instant createdAt
) {}
