package com.sakuramall.server.dto.review;

import java.time.LocalDateTime;

public record ProductReviewResponse(
        Long id,
        Long productId,
        String productName,
        Long userId,
        String username,
        String nickname,
        String avatar,
        Integer rating,
        String content,
        LocalDateTime createdAt
) {
}
