package com.campusconnect.dto.common;

import com.campusconnect.enums.NotificationType;
import java.time.Instant;

public record NotificationDto(
        Long id,
        String title,
        String message,
        NotificationType type,
        Long referenceId,
        boolean read,
        Instant createdAt
) {}
