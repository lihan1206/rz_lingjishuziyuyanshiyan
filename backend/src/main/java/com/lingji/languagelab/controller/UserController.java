package com.lingji.languagelab.controller;

import com.lingji.languagelab.config.CurrentUser;
import com.lingji.languagelab.domain.Role;
import com.lingji.languagelab.dto.auth.LoggedInUser;
import com.lingji.languagelab.dto.user.UserResponse;
import com.lingji.languagelab.dto.user.UserUpsertRequest;
import com.lingji.languagelab.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public List<UserResponse> list(@CurrentUser LoggedInUser currentUser,
                                   @RequestParam(value = "role", required = false) Role role) {
        return userService.listUsers(currentUser, role);
    }

    @PostMapping
    public UserResponse create(@CurrentUser LoggedInUser currentUser, @Valid @RequestBody UserUpsertRequest request) {
        return userService.createUser(currentUser, request);
    }

    @PutMapping("/{id}")
    public UserResponse update(@CurrentUser LoggedInUser currentUser,
                               @PathVariable Long id,
                               @Valid @RequestBody UserUpsertRequest request) {
        return userService.updateUser(currentUser, id, request);
    }

    @DeleteMapping("/{id}")
    public void disable(@CurrentUser LoggedInUser currentUser, @PathVariable Long id) {
        userService.disableUser(currentUser, id);
    }
}
