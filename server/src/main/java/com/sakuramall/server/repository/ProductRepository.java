package com.sakuramall.server.repository;

import com.sakuramall.server.domain.Product;
import com.sakuramall.server.domain.enums.ProductStatus;
import com.sakuramall.server.domain.enums.ProductType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    Optional<Product> findByIdAndStatus(Long id, ProductStatus status);
    long countByStatus(ProductStatus status);
    long countByProductType(ProductType productType);
    long countByStockLessThanEqual(Integer stock);
    List<Product> findTop6ByOrderBySalesDescIdDesc();
    List<Product> findTop6ByStockLessThanEqualOrderByStockAscIdAsc(Integer stock);

    @Query("SELECT DISTINCT p.ipSeries FROM Product p WHERE p.status = 'ON_SALE' ORDER BY p.ipSeries ASC")
    List<String> findDistinctOnSaleIpSeries();
}
