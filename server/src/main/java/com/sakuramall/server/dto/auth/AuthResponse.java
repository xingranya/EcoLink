package com.sakuramall.server.dto.auth;

import com.sakuramall.server.dto.user.UserMeResponse;

public record AuthResponse(String token, UserMeResponse user) {
}
