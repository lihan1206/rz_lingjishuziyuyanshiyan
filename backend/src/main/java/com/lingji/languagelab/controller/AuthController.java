package com.lingji.languagelab.controller;

import com.lingji.languagelab.config.CurrentUser;
import com.lingji.languagelab.dto.auth.LoggedInUser;
import com.lingji.languagelab.dto.auth.LoginRequest;
import com.lingji.languagelab.dto.auth.LoginResponse;
import com.lingji.languagelab.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @org.springframework.web.bind.annotation.RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public LoggedInUser me(@CurrentUser LoggedInUser currentUser) {
        return authService.getCurrentUser(currentUser);
    }

    @PostMapping("/logout")
    public void logout(HttpServletRequest request, @RequestHeader(value = "Authorization", required = false) String authorization,
                       @RequestHeader(value = "X-Auth-Token", required = false) String xAuthToken) {
        String token = null;
        if (authorization != null && authorization.startsWith("Bearer ")) {
            token = authorization.substring("Bearer ".length()).trim();
        } else if (xAuthToken != null && !xAuthToken.isBlank()) {
            token = xAuthToken.trim();
        }
        authService.logout(token);
    }
}
