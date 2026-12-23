package com.sakuramall.server.controller.admin;

import com.sakuramall.server.common.ApiResponse;
import com.sakuramall.server.domain.User;
import com.sakuramall.server.domain.enums.UserStatus;
import com.sakuramall.server.exception.BizException;
import com.sakuramall.server.repository.OrderRepository;
import com.sakuramall.server.repository.UserRepository;
import com.sakuramall.server.security.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 后台用户管理接口
 */
@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserController {
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    public AdminUserController(UserRepository userRepository, OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status) {
        PageRequest pageReq = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (keyword != null && !keyword.isBlank()) {
                String like = "%" + keyword.trim() + "%";
                predicates.add(cb.or(
                        cb.like(root.get("username"), like),
                        cb.like(root.get("nickname"), like),
                        cb.like(root.get("email"), like)
                ));
            }
            if (role != null && !role.isBlank()) {
                predicates.add(cb.equal(root.get("role"), role.trim().toUpperCase()));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), UserStatus.valueOf(status.trim().toUpperCase())));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<User> result = userRepository.findAll(spec, pageReq);
        List<Map<String, Object>> content = result.getContent().stream().map(this::toMap).toList();
        return ApiResponse.ok(Map.of(
                "content", content,
                "totalElements", result.getTotalElements(),
                "totalPages", result.getTotalPages(),
                "number", result.getNumber()
        ));
    }

    @PutMapping("/{id}/status")
    public ApiResponse<Map<String, Object>> updateStatus(@PathVariable long id, @Valid @RequestBody StatusReq req) {
        Long currentUserId = SecurityUtils.currentUserId();
        if (currentUserId.equals(id)) {
            throw new BizException(4009, "不能禁用当前正在登录的管理员账号");
        }
        User user = userRepository.findById(id).orElseThrow(() -> new BizException(4040, "用户不存在"));
        user.setStatus(UserStatus.valueOf(req.status().trim().toUpperCase()));
        return ApiResponse.ok(toMap(userRepository.save(user)));
    }

    @PutMapping("/{id}/role")
    public ApiResponse<Map<String, Object>> updateRole(@PathVariable long id, @Valid @RequestBody RoleReq req) {
        Long currentUserId = SecurityUtils.currentUserId();
        String role = req.role().trim().toUpperCase();
        if (!"USER".equals(role) && !"ADMIN".equals(role)) {
            throw new BizException(4001, "角色仅支持 USER 或 ADMIN");
        }
        if (currentUserId.equals(id) && !"ADMIN".equals(role)) {
            throw new BizException(4009, "不能取消当前登录管理员的管理权限");
        }
        User user = userRepository.findById(id).orElseThrow(() -> new BizException(4040, "用户不存在"));
        user.setRole(role);
        return ApiResponse.ok(toMap(userRepository.save(user)));
    }

    private Map<String, Object> toMap(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("nickname", u.getNickname());
        m.put("email", u.getEmail());
        m.put("phone", u.getPhone());
        m.put("avatar", u.getAvatar());
        m.put("role", u.getRole());
        m.put("status", u.getStatus().name());
        m.put("orderCount", orderRepository.countByUserId(u.getId()));
        m.put("createdAt", u.getCreatedAt() != null ? u.getCreatedAt().toString() : "");
        return m;
    }

    public record StatusReq(@NotBlank String status) {
    }

    public record RoleReq(@NotBlank String role) {
    }
}
