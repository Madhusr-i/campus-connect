package com.campusconnect.dto.student;

public record StudentSkillDto(
        Long id,
        Long skillId,
        String name,
        String category,
        String proficiency
) {}
