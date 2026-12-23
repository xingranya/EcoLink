package com.sakuramall.server.dto.favorite;

import com.sakuramall.server.domain.enums.DeliveryType;
import com.sakuramall.server.domain.enums.ProductType;

import java.math.BigDecimal;

public record FavoriteItemResponse(
        Long id,
        Long productId,
        String productName,
        String productImage,
        BigDecimal price,
        ProductType productType,
        DeliveryType deliveryType,
        String ipSeries
) {
}
