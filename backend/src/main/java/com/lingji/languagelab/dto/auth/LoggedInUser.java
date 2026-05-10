package com.lingji.languagelab.dto.auth;

import com.lingji.languagelab.domain.Role;
import com.lingji.languagelab.domain.User;

public record LoggedInUser(Long id, String username, String name, Role role, String token) {
    public static LoggedInUser from(User user, String token) {
        return new LoggedInUser(user.getId(), user.getUsername(), user.getName(), user.getRole(), token);
    }
}
