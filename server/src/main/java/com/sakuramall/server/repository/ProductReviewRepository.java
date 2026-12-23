package com.sakuramall.server.repository;

import com.sakuramall.server.domain.ProductReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface ProductReviewRepository extends JpaRepository<ProductReview, Long>, JpaSpecificationExecutor<ProductReview> {
    List<ProductReview> findByProductIdOrderByCreatedAtDescIdDesc(Long productId);
    long countByProductId(Long productId);
}
