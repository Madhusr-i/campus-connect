package com.campusconnect.dto.student;

import java.time.Instant;

public record ResumeDto(
        Long id,
        String fileName,
        String contentType,
        long fileSize,
        boolean primary,
        String downloadUrl,
        Instant uploadedAt
) {}
