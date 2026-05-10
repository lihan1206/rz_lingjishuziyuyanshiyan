package com.lingji.languagelab.config;

import com.lingji.languagelab.domain.AuthToken;
import com.lingji.languagelab.dto.auth.LoggedInUser;
import com.lingji.languagelab.repository.AuthTokenRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class RequestUserFilter extends OncePerRequestFilter {

    private final AuthTokenRepository authTokenRepository;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/api/auth/login")
                || path.startsWith("/actuator")
                || path.startsWith("/error")
                || path.startsWith("/files/")
                || path.equals("/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        resolveUser(request).ifPresent(user -> request.setAttribute(CurrentUserArgumentResolver.ATTR_USER, user));
        filterChain.doFilter(request, response);
    }

    private Optional<LoggedInUser> resolveUser(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            header = request.getHeader("X-Auth-Token");
        } else {
            header = header.substring("Bearer ".length()).trim();
        }
        if (header == null || header.isBlank()) {
            return Optional.empty();
        }
        String tokenValue = header.trim();
        return authTokenRepository.findByToken(tokenValue)
                .filter(this::isValid)
                .filter(token -> Boolean.TRUE.equals(token.getUser().getEnabled()))
                .map(token -> {
                    token.setLastUsedAt(LocalDateTime.now());
                    authTokenRepository.save(token);
                    return LoggedInUser.from(token.getUser(), token.getToken());
                });
    }

    private boolean isValid(AuthToken token) {
        return token.getExpiresAt() == null || token.getExpiresAt().isAfter(LocalDateTime.now());
    }
}
