package com.lingji.languagelab.dto.user;

import com.lingji.languagelab.domain.Role;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String username,
        String name,
        Role role,
        boolean enabled,
        LocalDateTime createdAt
) {
}
