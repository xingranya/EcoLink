package com.sakuramall.server.dto.order;

import com.sakuramall.server.domain.enums.OrderStatus;

import java.time.LocalDateTime;

public record OrderStatusLogResponse(
        Long id,
        OrderStatus fromStatus,
        OrderStatus toStatus,
        String note,
        LocalDateTime createdAt
) {
}
