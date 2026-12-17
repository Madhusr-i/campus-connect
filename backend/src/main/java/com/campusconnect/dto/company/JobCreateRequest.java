package com.campusconnect.dto.company;

import com.campusconnect.enums.JobType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record JobCreateRequest(
        @NotBlank(message = "Job title is required")
        @Size(max = 160)
        String title,

        @NotBlank(message = "Role name is required")
        @Size(max = 120)
        String roleName,

        @NotBlank(message = "Job description is required")
        @Size(max = 6000)
        String description,

        @NotBlank(message = "Required skills are required")
        @Size(max = 1000)
        String requiredSkills,

        @Size(max = 100)
        String salaryPackage,

        @NotBlank(message = "Location is required")
        @Size(max = 150)
        String location,

        JobType jobType,

        @Size(max = 3000)
        String eligibilityCriteria,

        @DecimalMin(value = "0.00", message = "Minimum CGPA must be >= 0")
        @DecimalMax(value = "10.00", message = "Minimum CGPA must be <= 10")
        BigDecimal minCgpa,

        @DecimalMin(value = "0.0", message = "Minimum experience cannot be negative")
        @DecimalMax(value = "50.0")
        BigDecimal minExperienceYears,

        boolean experienceRequired,
        LocalDate applicationDeadline,

        @Min(value = 1, message = "Openings must be at least 1")
        @Max(value = 5000)
        Integer openingsCount
) {}
