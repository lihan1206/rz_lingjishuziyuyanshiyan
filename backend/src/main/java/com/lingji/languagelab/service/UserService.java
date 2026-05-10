package com.lingji.languagelab.service;

import com.lingji.languagelab.domain.Role;
import com.lingji.languagelab.domain.User;
import com.lingji.languagelab.dto.auth.LoggedInUser;
import com.lingji.languagelab.dto.user.UserResponse;
import com.lingji.languagelab.dto.user.UserUpsertRequest;
import com.lingji.languagelab.exception.BusinessException;
import com.lingji.languagelab.exception.ForbiddenException;
import com.lingji.languagelab.exception.NotFoundException;
import com.lingji.languagelab.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers(LoggedInUser currentUser, Role role) {
        ensureAdmin(currentUser);
        List<User> users = role == null ? userRepository.findAll() : userRepository.findByRoleOrderByCreatedAtDesc(role);
        return users.stream().map(this::toResponse).toList();
    }

    @Transactional
    public UserResponse createUser(LoggedInUser currentUser, UserUpsertRequest request) {
        ensureAdmin(currentUser);
        if (userRepository.existsByUsername(request.username())) {
            throw new BusinessException("用户名已存在");
        }
        if (request.password() == null || request.password().isBlank()) {
            throw new BusinessException("新增用户时必须填写密码");
        }
        User user = new User();
        user.setUsername(request.username().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setName(request.name().trim());
        user.setRole(request.role());
        user.setEnabled(request.enabled() == null || request.enabled());
        return toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateUser(LoggedInUser currentUser, Long id, UserUpsertRequest request) {
        ensureAdmin(currentUser);
        User user = userRepository.findById(id).orElseThrow(() -> new NotFoundException("未找到指定用户"));
        user.setName(request.name().trim());
        user.setRole(request.role());
        if (request.enabled() != null) {
            user.setEnabled(request.enabled());
        }
        if (request.password() != null && !request.password().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        return toResponse(userRepository.save(user));
    }

    @Transactional
    public void disableUser(LoggedInUser currentUser, Long id) {
        ensureAdmin(currentUser);
        User user = userRepository.findById(id).orElseThrow(() -> new NotFoundException("未找到指定用户"));
        if (user.getId().equals(currentUser.id())) {
            throw new BusinessException("不能停用当前登录账号");
        }
        user.setEnabled(false);
        userRepository.save(user);
    }

    private void ensureAdmin(LoggedInUser currentUser) {
        if (currentUser == null || currentUser.role() != Role.ADMIN) {
            throw new ForbiddenException("无权访问该功能");
        }
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getName(),
                user.getRole(),
                Boolean.TRUE.equals(user.getEnabled()),
                user.getCreatedAt()
        );
    }
}
