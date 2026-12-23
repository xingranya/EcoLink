package com.sakuramall.server.dto.review;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateReviewRequest(
        @NotNull(message = "评分不能为空")
        @Min(value = 1, message = "评分最低 1 分")
        @Max(value = 5, message = "评分最高 5 分")
        Integer rating,
        @NotBlank(message = "评价内容不能为空")
        @Size(min = 2, max = 500, message = "评价内容需在 2-500 字之间")
        String content
) {
}
