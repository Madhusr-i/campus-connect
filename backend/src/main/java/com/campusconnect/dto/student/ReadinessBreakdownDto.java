package com.campusconnect.dto.student;

import java.util.List;

public record ReadinessBreakdownDto(
        int profileCompletion,
        int placementReadinessScore,
        int resumeScore,
        String readinessLevel,
        List<String> strengths,
        List<String> recommendations
) {}
