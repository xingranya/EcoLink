package com.sakuramall.server.dto.order;

import java.util.List;

public record CreateOrderRequest(
        Long addressId,
        List<Long> cartItemIds
) {
}
