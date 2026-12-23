package com.sakuramall.server.controller.admin;

import com.sakuramall.server.common.ApiResponse;
import com.sakuramall.server.domain.ProductReview;
import com.sakuramall.server.dto.review.ProductReviewResponse;
import com.sakuramall.server.repository.ProductReviewRepository;
import com.sakuramall.server.service.ReviewService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 后台商品评价管理接口
 */
@RestController
@RequestMapping("/api/v1/admin/reviews")
public class AdminReviewController {
    private final ProductReviewRepository reviewRepository;
    private final ReviewService reviewService;

    public AdminReviewController(ProductReviewRepository reviewRepository, ReviewService reviewService) {
        this.reviewRepository = reviewRepository;
        this.reviewService = reviewService;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ApiResponse<Map<String, Object>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer rating) {
        PageRequest pageReq = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        Specification<ProductReview> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (keyword != null && !keyword.isBlank()) {
                String like = "%" + keyword.trim() + "%";
                predicates.add(cb.or(
                        cb.like(root.get("content"), like),
                        cb.like(root.get("product").get("name"), like),
                        cb.like(root.get("user").get("nickname"), like)
                ));
            }
            if (rating != null) {
                predicates.add(cb.equal(root.get("rating"), rating));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<ProductReview> result = reviewRepository.findAll(spec, pageReq);
        List<ProductReviewResponse> content = result.getContent().stream().map(reviewService::toResponse).toList();
        return ApiResponse.ok(Map.of(
                "content", content,
                "totalElements", result.getTotalElements(),
                "totalPages", result.getTotalPages(),
                "number", result.getNumber()
        ));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable long id) {
        reviewService.deleteByAdmin(id);
        return ApiResponse.ok(null);
    }
}
