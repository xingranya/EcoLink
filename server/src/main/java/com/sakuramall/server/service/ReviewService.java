package com.sakuramall.server.service;

import com.sakuramall.server.domain.Product;
import com.sakuramall.server.domain.ProductReview;
import com.sakuramall.server.domain.User;
import com.sakuramall.server.dto.review.CreateReviewRequest;
import com.sakuramall.server.dto.review.ProductReviewResponse;
import com.sakuramall.server.exception.BizException;
import com.sakuramall.server.repository.ProductRepository;
import com.sakuramall.server.repository.ProductReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class ReviewService {
    private final ProductReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final AuthService authService;

    public ReviewService(ProductReviewRepository reviewRepository,
                         ProductRepository productRepository,
                         AuthService authService) {
        this.reviewRepository = reviewRepository;
        this.productRepository = productRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public List<ProductReviewResponse> listByProduct(Long productId) {
        return reviewRepository.findByProductIdOrderByCreatedAtDescIdDesc(productId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ProductReviewResponse create(Long productId, CreateReviewRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new BizException(4041, "商品不存在"));
        User user = authService.getCurrentUserEntity();

        ProductReview review = new ProductReview();
        review.setProduct(product);
        review.setUser(user);
        review.setRating(request.rating());
        review.setContent(request.content().trim());
        reviewRepository.save(review);

        recalculateProductRating(product);
        return toResponse(review);
    }

    @Transactional
    public void deleteByAdmin(Long reviewId) {
        ProductReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new BizException(4046, "评价不存在"));
        Product product = review.getProduct();
        reviewRepository.delete(review);
        reviewRepository.flush();
        recalculateProductRating(product);
    }

    public void recalculateProductRating(Product product) {
        List<ProductReview> reviews = reviewRepository.findByProductIdOrderByCreatedAtDescIdDesc(product.getId());
        if (reviews.isEmpty()) {
            product.setRatingAvg(new BigDecimal("5.00"));
            product.setReviewCount(0);
        } else {
            double avg = reviews.stream().mapToInt(ProductReview::getRating).average().orElse(5.0);
            product.setRatingAvg(BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP));
            product.setReviewCount(reviews.size());
        }
        productRepository.save(product);
    }

    public ProductReviewResponse toResponse(ProductReview review) {
        User u = review.getUser();
        return new ProductReviewResponse(
                review.getId(),
                review.getProduct().getId(),
                review.getProduct().getName(),
                u.getId(),
                u.getUsername(),
                u.getNickname(),
                u.getAvatar(),
                review.getRating(),
                review.getContent(),
                review.getCreatedAt()
        );
    }
}
