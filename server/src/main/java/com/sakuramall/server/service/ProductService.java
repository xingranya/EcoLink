package com.sakuramall.server.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sakuramall.server.common.PageResult;
import com.sakuramall.server.domain.Category;
import com.sakuramall.server.domain.Product;
import com.sakuramall.server.domain.enums.DeliveryType;
import com.sakuramall.server.domain.enums.ProductStatus;
import com.sakuramall.server.domain.enums.ProductType;
import com.sakuramall.server.dto.product.CategoryResponse;
import com.sakuramall.server.dto.product.ProductDetailResponse;
import com.sakuramall.server.dto.product.ProductItemResponse;
import com.sakuramall.server.exception.BizException;
import com.sakuramall.server.repository.CategoryRepository;
import com.sakuramall.server.repository.ProductImageRepository;
import com.sakuramall.server.repository.ProductRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class ProductService {
    private static final TypeReference<LinkedHashMap<String, String>> MAP_TYPE = new TypeReference<>() {};

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final ObjectMapper objectMapper;

    public ProductService(CategoryRepository categoryRepository,
                          ProductRepository productRepository,
                          ProductImageRepository productImageRepository,
                          ObjectMapper objectMapper) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.productImageRepository = productImageRepository;
        this.objectMapper = objectMapper;
    }

    public List<CategoryResponse> categories(String productType) {
        List<Category> rows;
        if (productType != null && !productType.isBlank()) {
            rows = categoryRepository.findByEnabledTrueAndProductTypeOrderBySortAscIdAsc(ProductType.valueOf(productType.trim().toUpperCase()));
        } else {
            rows = categoryRepository.findByEnabledTrueOrderBySortAscIdAsc();
        }
        return rows.stream()
                .map(c -> new CategoryResponse(c.getId(), c.getName(), c.getProductType(), c.getSort(), c.getEnabled()))
                .toList();
    }

    public List<String> listIpSeries() {
        return productRepository.findDistinctOnSaleIpSeries();
    }

    public PageResult<ProductItemResponse> listProducts(
            String keyword,
            String productType,
            Long categoryId,
            String ipSeries,
            String deliveryType,
            Boolean featured,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String sort,
            int page,
            int size
    ) {
        Sort sortObj = Objects.requireNonNull(buildSort(sort));
        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), ProductStatus.ON_SALE));
            if (keyword != null && !keyword.isBlank()) {
                String like = "%" + keyword.trim() + "%";
                predicates.add(cb.or(
                        cb.like(root.get("name"), like),
                        cb.like(root.get("subtitle"), like),
                        cb.like(root.get("ipSeries"), like)
                ));
            }
            if (productType != null && !productType.isBlank()) {
                predicates.add(cb.equal(root.get("productType"), ProductType.valueOf(productType.trim().toUpperCase())));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (ipSeries != null && !ipSeries.isBlank()) {
                predicates.add(cb.equal(root.get("ipSeries"), ipSeries.trim()));
            }
            if (deliveryType != null && !deliveryType.isBlank()) {
                predicates.add(cb.equal(root.get("deliveryType"), DeliveryType.valueOf(deliveryType.trim().toUpperCase())));
            }
            if (Boolean.TRUE.equals(featured)) {
                predicates.add(cb.isTrue(root.get("isFeatured")));
            }
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<Product> result = productRepository.findAll(spec, PageRequest.of(Math.max(page, 1) - 1, Math.max(size, 1), sortObj));
        List<ProductItemResponse> list = result.getContent().stream().map(this::toItem).toList();
        return new PageResult<>(list, page, size, result.getTotalElements());
    }

    public ProductDetailResponse productDetail(Long id) {
        Product product = productRepository.findByIdAndStatus(id, ProductStatus.ON_SALE)
                .orElseThrow(() -> new BizException(4041, "商品不存在或已下架"));
        List<String> images = productImageRepository.findByProductIdOrderBySortAscIdAsc(id)
                .stream().map(it -> it.getImageUrl()).toList();
        if (images.isEmpty() && product.getMainImage() != null) {
            images = List.of(product.getMainImage());
        }
        return new ProductDetailResponse(
                product.getId(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getProductType(),
                product.getDeliveryType(),
                product.getIpSeries(),
                product.getName(),
                product.getSubtitle(),
                product.getPrice(),
                product.getOriginalPrice(),
                product.getStock(),
                product.getSales(),
                product.getDetail(),
                product.getMainImage(),
                images,
                Boolean.TRUE.equals(product.getIsFeatured()),
                product.getRatingAvg(),
                product.getReviewCount(),
                parseSpecMeta(product.getSpecMeta()),
                product.getStatus()
        );
    }

    public ProductItemResponse toItem(Product product) {
        Category category = product.getCategory();
        return new ProductItemResponse(
                product.getId(),
                category.getId(),
                category.getName(),
                product.getProductType(),
                product.getDeliveryType(),
                product.getIpSeries(),
                product.getName(),
                product.getSubtitle(),
                product.getPrice(),
                product.getOriginalPrice(),
                product.getStock(),
                product.getSales(),
                product.getMainImage(),
                Boolean.TRUE.equals(product.getIsFeatured()),
                product.getRatingAvg(),
                product.getReviewCount(),
                parseSpecMeta(product.getSpecMeta()),
                product.getStatus()
        );
    }

    public Map<String, String> parseSpecMeta(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            return objectMapper.readValue(json, MAP_TYPE);
        } catch (Exception ex) {
            return Collections.emptyMap();
        }
    }

    private Sort buildSort(String sort) {
        if (sort == null || sort.isBlank() || "comprehensive".equalsIgnoreCase(sort)) {
            return Sort.by(Sort.Order.desc("isFeatured"), Sort.Order.desc("sales"), Sort.Order.desc("id"));
        }
        return switch (sort) {
            case "sales" -> Sort.by(Sort.Order.desc("sales"), Sort.Order.desc("id"));
            case "price_asc" -> Sort.by(Sort.Order.asc("price"), Sort.Order.desc("id"));
            case "price_desc" -> Sort.by(Sort.Order.desc("price"), Sort.Order.desc("id"));
            case "rating" -> Sort.by(Sort.Order.desc("ratingAvg"), Sort.Order.desc("reviewCount"));
            case "latest" -> Sort.by(Sort.Order.desc("id"));
            default -> Sort.by(Sort.Order.desc("sales"), Sort.Order.desc("id"));
        };
    }
}
