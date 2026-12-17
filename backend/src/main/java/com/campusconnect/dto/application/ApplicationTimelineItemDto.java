package com.campusconnect.dto.application;

import com.campusconnect.enums.ApplicationStatus;
import java.time.Instant;

public record ApplicationTimelineItemDto(
        Long id,
        ApplicationStatus previousStatus,
        ApplicationStatus newStatus,
        String changedByName,
        String remarks,
        Instant changedAt
) {}
