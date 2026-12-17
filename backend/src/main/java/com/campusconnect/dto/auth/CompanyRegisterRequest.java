package com.campusconnect.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CompanyRegisterRequest(
        @NotBlank(message = "Recruiter first name is required")
        @Size(max = 80)
        String firstName,

        @NotBlank(message = "Recruiter last name is required")
        @Size(max = 80)
        String lastName,

        @NotBlank(message = "Username is required")
        @Size(min = 3, max = 60)
        @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Username can only contain letters, numbers, dots, underscores, and hyphens")
        String username,

        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        String email,

        @NotBlank(message = "Password is required")
        @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,72}$",
                message = "Password must be 8-72 characters and include uppercase, lowercase, number, and special character"
        )
        String password,

        @NotBlank(message = "Company name is required")
        @Size(max = 160)
        String companyName,

        @Size(max = 100)
        String industry,

        @Size(max = 150)
        String location,

        @Size(max = 255)
        String website,

        @Size(max = 30)
        String contactPhone,

        String description
) {}
