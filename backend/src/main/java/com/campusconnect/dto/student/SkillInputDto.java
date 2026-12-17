package com.campusconnect.dto.student;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SkillInputDto(
        @NotBlank(message = "Skill name is required")
        @Size(max = 80)
        String name,
        @Size(max = 30)
        String proficiency,
        @Size(max = 60)
        String category
) {}
