package com.sakuramall.server.repository;

import com.sakuramall.server.domain.Category;
import com.sakuramall.server.domain.enums.ProductType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findByEnabledTrueOrderBySortAscIdAsc();
    List<Category> findByEnabledTrueAndProductTypeOrderBySortAscIdAsc(ProductType productType);
    List<Category> findAllByOrderBySortAscIdAsc();
}
