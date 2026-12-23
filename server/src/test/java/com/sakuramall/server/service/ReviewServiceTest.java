package com.sakuramall.server.service;

import com.sakuramall.server.domain.Product;
import com.sakuramall.server.domain.ProductReview;
import com.sakuramall.server.domain.User;
import com.sakuramall.server.dto.review.CreateReviewRequest;
import com.sakuramall.server.dto.review.ProductReviewResponse;
import com.sakuramall.server.repository.ProductRepository;
import com.sakuramall.server.repository.ProductReviewRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ProductReviewRepository reviewRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private AuthService authService;

    @InjectMocks
    private ReviewService reviewService;

    @Test
    void createReview_shouldRecalculateProductRatingAverage() {
        Product product = new Product();
        product.setId(7L);
        product.setName("《葬送的芙莉莲》蓝光盒装");

        User user = new User();
        user.setId(1L);
        user.setUsername("demo");
        user.setNickname("星苒漫迷");

        ProductReview existing = new ProductReview();
        existing.setId(1L);
        existing.setProduct(product);
        existing.setUser(user);
        existing.setRating(4);
        existing.setContent("画质很好");

        ProductReview newlyAdded = new ProductReview();
        newlyAdded.setId(2L);
        newlyAdded.setProduct(product);
        newlyAdded.setUser(user);
        newlyAdded.setRating(5);
        newlyAdded.setContent("蓝光典藏质感满分");

        when(productRepository.findById(7L)).thenReturn(Optional.of(product));
        when(authService.getCurrentUserEntity()).thenReturn(user);
        when(reviewRepository.save(any(ProductReview.class))).thenAnswer(inv -> {
            ProductReview r = inv.getArgument(0);
            r.setId(2L);
            return r;
        });
        when(reviewRepository.findByProductIdOrderByCreatedAtDescIdDesc(7L)).thenReturn(List.of(newlyAdded, existing));

        ProductReviewResponse resp = reviewService.create(7L, new CreateReviewRequest(5, "蓝光典藏质感满分"));
        assertThat(resp.rating()).isEqualTo(5);
        assertThat(product.getReviewCount()).isEqualTo(2);
        assertThat(product.getRatingAvg()).isEqualByComparingTo(new BigDecimal("4.50"));
    }
}
