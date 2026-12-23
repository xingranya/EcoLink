package com.sakuramall.server.dto.user;

public record UserMeResponse(
        Long id,
        String username,
        String nickname,
        String email,
        String phone,
        String avatar,
        String role
) {
}
