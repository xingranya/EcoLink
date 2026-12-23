package com.sakuramall.server.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "昵称不能为空")
        @Size(max = 50, message = "昵称最长 50 个字符")
        String nickname,
        String email,
        String phone,
        String avatar
) {
}
