package com.sakuramall.server.dto.address;

import jakarta.validation.constraints.NotBlank;

public record AddressUpsertRequest(
        @NotBlank(message = "收货人不能为空") String receiverName,
        @NotBlank(message = "联系电话不能为空") String receiverPhone,
        @NotBlank(message = "详细地址不能为空") String detail,
        Boolean isDefault
) {
}
