package com.lingji.languagelab.dto.user;

import com.lingji.languagelab.domain.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserUpsertRequest(
        @NotBlank(message = "用户名不能为空")
        @Size(min = 3, max = 50, message = "用户名长度需在3到50个字符之间")
        String username,

        @Size(min = 6, max = 50, message = "密码长度需在6到50个字符之间")
        String password,

        @NotBlank(message = "姓名不能为空")
        @Size(max = 100, message = "姓名不能超过100个字符")
        String name,

        @NotNull(message = "角色不能为空")
        Role role,

        Boolean enabled
) {
}
