package com.sakuramall.server.dto.product;

import com.sakuramall.server.domain.enums.ProductType;

public record CategoryResponse(
        Long id,
        String name,
        ProductType productType,
        Integer sort,
        Boolean enabled
) {
}
