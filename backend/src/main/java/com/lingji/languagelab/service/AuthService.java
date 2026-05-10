package com.lingji.languagelab.service;

import com.lingji.languagelab.domain.AuthToken;
import com.lingji.languagelab.domain.User;
import com.lingji.languagelab.dto.auth.LoggedInUser;
import com.lingji.languagelab.dto.auth.LoginRequest;
import com.lingji.languagelab.dto.auth.LoginResponse;
import com.lingji.languagelab.exception.BusinessException;
import com.lingji.languagelab.exception.UnauthorizedException;
import com.lingji.languagelab.repository.AuthTokenRepository;
import com.lingji.languagelab.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final AuthTokenRepository authTokenRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new UnauthorizedException("用户名或密码错误"));
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new UnauthorizedException("当前账号已停用，请联系管理员");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("用户名或密码错误");
        }
        authTokenRepository.findAll().stream()
                .filter(token -> token.getUser().getId().equals(user.getId()))
                .forEach(authTokenRepository::delete);
        AuthToken token = new AuthToken();
        token.setUser(user);
        token.setToken(UUID.randomUUID().toString().replace("-", ""));
        token.setExpiresAt(LocalDateTime.now().plusDays(7));
        authTokenRepository.save(token);
        return new LoginResponse(LoggedInUser.from(user, token.getToken()));
    }

    @Transactional(readOnly = true)
    public LoggedInUser getCurrentUser(LoggedInUser currentUser) {
        if (currentUser == null) {
            throw new UnauthorizedException("未登录，请先登录");
        }
        return currentUser;
    }

    @Transactional
    public void logout(String tokenValue) {
        if (tokenValue == null || tokenValue.isBlank()) {
            throw new BusinessException("退出登录失败");
        }
        authTokenRepository.findByToken(tokenValue).ifPresent(authTokenRepository::delete);
    }
}
