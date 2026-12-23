package com.sakuramall.server.dto.order;

import com.sakuramall.server.domain.enums.ProductType;

import java.time.LocalDateTime;

public record DigitalCodeResponse(
        Long orderItemId,
        Long orderId,
        String orderNo,
        Long productId,
        String productName,
        String productImage,
        ProductType productType,
        String ipSeries,
        String digitalCode,
        LocalDateTime paidAt
) {
}
