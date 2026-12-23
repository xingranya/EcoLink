package com.sakuramall.server.controller;

import com.sakuramall.server.common.ApiResponse;
import com.sakuramall.server.dto.review.CreateReviewRequest;
import com.sakuramall.server.dto.review.ProductReviewResponse;
import com.sakuramall.server.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/products/{productId}/reviews")
public class ReviewController {
    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public ApiResponse<List<ProductReviewResponse>> list(@PathVariable Long productId) {
        return ApiResponse.ok(reviewService.listByProduct(productId));
    }

    @PostMapping
    public ApiResponse<ProductReviewResponse> create(@PathVariable Long productId,
                                                     @Valid @RequestBody CreateReviewRequest request) {
        return ApiResponse.ok(reviewService.create(productId, request));
    }
}
