package com.campusconnect.dto.company;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CompanyProfileUpdateRequest(
        @NotBlank(message = "Company name is required")
        @Size(max = 160)
        String companyName,
        @Size(max = 100) String industry,
        @Size(max = 4000) String description,
        @Size(max = 255) String website,
        @Size(max = 150) String location,
        @Email(message = "Invalid contact email")
        @Size(max = 150) String contactEmail,
        @Size(max = 30) String contactPhone
) {}
