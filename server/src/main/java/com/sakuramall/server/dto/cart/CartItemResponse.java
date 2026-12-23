package com.sakuramall.server.dto.cart;

import com.sakuramall.server.domain.enums.DeliveryType;
import com.sakuramall.server.domain.enums.ProductType;

import java.math.BigDecimal;

public record CartItemResponse(
        Long id,
        Long productId,
        String productName,
        String productImage,
        ProductType productType,
        DeliveryType deliveryType,
        String ipSeries,
        BigDecimal price,
        Integer quantity,
        Integer stock,
        BigDecimal subtotal
) {
}
