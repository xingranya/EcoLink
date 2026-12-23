package com.sakuramall.server.dto.order;

import com.sakuramall.server.domain.enums.DeliveryMode;
import com.sakuramall.server.domain.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        String orderNo,
        OrderStatus status,
        DeliveryMode deliveryMode,
        BigDecimal totalAmount,
        String receiverName,
        String receiverPhone,
        String receiverAddress,
        String trackingCompany,
        String trackingNo,
        LocalDateTime paidAt,
        LocalDateTime shippedAt,
        LocalDateTime completedAt,
        LocalDateTime createdAt,
        List<OrderItemResponse> items,
        List<OrderStatusLogResponse> statusLogs
) {
}
