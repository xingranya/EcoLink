package com.sakuramall.server.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "用户名不能为空")
        @Size(min = 3, max = 30, message = "用户名长度需在 3-30 个字符之间")
        String username,
        @NotBlank(message = "密码不能为空")
        @Size(min = 6, max = 60, message = "密码长度至少 6 位")
        String password,
        @NotBlank(message = "昵称不能为空")
        @Size(max = 50, message = "昵称最长 50 个字符")
        String nickname,
        String email,
        String phone
) {
}
