package com.sakuramall.server.dto.order;

import com.sakuramall.server.domain.enums.DeliveryType;
import com.sakuramall.server.domain.enums.ProductType;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long id,
        Long productId,
        ProductType productType,
        DeliveryType deliveryType,
        String productName,
        String productImage,
        BigDecimal salePrice,
        Integer quantity,
        BigDecimal subtotal,
        String digitalCode
) {
}
