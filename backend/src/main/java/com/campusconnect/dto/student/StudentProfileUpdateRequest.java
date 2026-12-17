package com.campusconnect.dto.student;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record StudentProfileUpdateRequest(
        @Size(max = 80) String firstName,
        @Size(max = 80) String lastName,
        @Size(max = 30) String phone,
        @Size(max = 2000) String bio,
        @Size(max = 160) String collegeName,
        @Size(max = 100) String degree,
        @Size(max = 100) String branch,
        @Min(value = 1990, message = "Invalid graduation year")
        @Max(value = 2040, message = "Invalid graduation year")
        Integer graduationYear,
        @DecimalMin(value = "0.00", message = "CGPA must be between 0.00 and 10.00")
        @DecimalMax(value = "10.00", message = "CGPA must be between 0.00 and 10.00")
        BigDecimal cgpa,
        boolean hasExperience,
        @DecimalMin(value = "0.0", message = "Years of experience cannot be negative")
        @DecimalMax(value = "50.0", message = "Years of experience seems too high")
        BigDecimal yearsOfExperience,
        @Size(max = 120) String previousJobTitle,
        @Size(max = 120) String previousCompany,
        @Size(max = 2000) String experienceSummary,
        @Size(max = 255) String linkedinUrl,
        @Size(max = 255) String githubUrl,
        @Size(max = 255) String portfolioUrl
) {}
