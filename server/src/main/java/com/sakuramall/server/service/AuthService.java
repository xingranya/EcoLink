package com.sakuramall.server.service;

import com.sakuramall.server.domain.User;
import com.sakuramall.server.domain.enums.UserStatus;
import com.sakuramall.server.dto.auth.AuthResponse;
import com.sakuramall.server.dto.auth.LoginRequest;
import com.sakuramall.server.dto.auth.RegisterRequest;
import com.sakuramall.server.dto.user.UpdateProfileRequest;
import com.sakuramall.server.dto.user.UserMeResponse;
import com.sakuramall.server.exception.BizException;
import com.sakuramall.server.repository.UserRepository;
import com.sakuramall.server.security.JwtTokenProvider;
import com.sakuramall.server.security.SecurityUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new BizException(4002, "用户名已存在");
        }
        User user = new User();
        user.setUsername(request.username().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setNickname(request.nickname().trim());
        user.setEmail(request.email() != null && !request.email().isBlank() ? request.email().trim() : null);
        user.setPhone(request.phone() != null && !request.phone().isBlank() ? request.phone().trim() : null);
        user.setRole("USER");
        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);
        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername(), user.getRole());
        return new AuthResponse(token, toUserMe(user));
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username().trim())
                .orElseThrow(() -> new BizException(4003, "账号或密码错误"));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BizException(4004, "该账号已被管理员禁用");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BizException(4003, "账号或密码错误");
        }
        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername(), user.getRole());
        return new AuthResponse(token, toUserMe(user));
    }

    @Transactional(readOnly = true)
    public UserMeResponse me() {
        return toUserMe(getCurrentUserEntity());
    }

    @Transactional
    public UserMeResponse updateProfile(UpdateProfileRequest request) {
        User user = getCurrentUserEntity();
        user.setNickname(request.nickname().trim());
        if (request.email() != null) {
            user.setEmail(request.email().isBlank() ? null : request.email().trim());
        }
        if (request.phone() != null) {
            user.setPhone(request.phone().isBlank() ? null : request.phone().trim());
        }
        if (request.avatar() != null && !request.avatar().isBlank()) {
            user.setAvatar(request.avatar().trim());
        }
        userRepository.save(user);
        return toUserMe(user);
    }

    public User getCurrentUserEntity() {
        long userId = SecurityUtils.currentUserId();
        return userRepository.findById(userId).orElseThrow(() -> new BizException(4040, "用户不存在"));
    }

    public UserMeResponse toUserMe(User user) {
        return new UserMeResponse(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getEmail(),
                user.getPhone(),
                user.getAvatar(),
                user.getRole()
        );
    }
}
