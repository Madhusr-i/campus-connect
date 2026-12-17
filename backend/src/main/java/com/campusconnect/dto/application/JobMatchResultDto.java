package com.campusconnect.dto.application;

import java.util.List;

public record JobMatchResultDto(
        boolean eligible,
        int matchPercentage,
        List<String> eligibilityIssues,
        List<String> matchedSkills,
        List<String> missingSkills,
        List<String> explanationPoints,
        String summary
) {}
