package com.campusconnect.dto.admin;

import com.campusconnect.enums.Role;
import java.time.Instant;

public record UserManagementDto(
        Long id,
        String firstName,
        String lastName,
        String username,
        String email,
        Role role,
        boolean emailVerified,
        boolean active,
        Instant createdAt
) {}
