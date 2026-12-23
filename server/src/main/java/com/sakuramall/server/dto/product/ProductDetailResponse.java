package com.sakuramall.server.dto.product;

import com.sakuramall.server.domain.enums.DeliveryType;
import com.sakuramall.server.domain.enums.ProductStatus;
import com.sakuramall.server.domain.enums.ProductType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record ProductDetailResponse(
        Long id,
        Long categoryId,
        String categoryName,
        ProductType productType,
        DeliveryType deliveryType,
        String ipSeries,
        String name,
        String subtitle,
        BigDecimal price,
        BigDecimal originalPrice,
        Integer stock,
        Integer sales,
        String detail,
        String mainImage,
        List<String> images,
        Boolean isFeatured,
        BigDecimal ratingAvg,
        Integer reviewCount,
        Map<String, String> specMeta,
        ProductStatus status
) {
}
