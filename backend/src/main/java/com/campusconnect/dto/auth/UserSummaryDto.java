package com.campusconnect.dto.auth;

import com.campusconnect.enums.Role;

public record UserSummaryDto(
        Long id,
        String firstName,
        String lastName,
        String username,
        String email,
        Role role,
        boolean emailVerified,
        boolean active
) {}
