package com.sakuramall.server.dto.cart;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(
        List<CartItemResponse> items,
        BigDecimal totalAmount,
        boolean hasPhysical,
        boolean hasDigital
) {
}
