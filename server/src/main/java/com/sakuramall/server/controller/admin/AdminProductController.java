package com.sakuramall.server.controller.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sakuramall.server.common.ApiResponse;
import com.sakuramall.server.domain.Category;
import com.sakuramall.server.domain.Product;
import com.sakuramall.server.domain.ProductImage;
import com.sakuramall.server.domain.enums.DeliveryType;
import com.sakuramall.server.domain.enums.ProductStatus;
import com.sakuramall.server.domain.enums.ProductType;
import com.sakuramall.server.dto.product.ProductDetailResponse;
import com.sakuramall.server.dto.product.ProductItemResponse;
import com.sakuramall.server.exception.BizException;
import com.sakuramall.server.repository.CategoryRepository;
import com.sakuramall.server.repository.ProductImageRepository;
import com.sakuramall.server.repository.ProductRepository;
import com.sakuramall.server.service.ProductService;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/**
 * 后台商品管理接口
 */
@RestController
@RequestMapping("/api/v1/admin/products")
public class AdminProductController {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductImageRepository productImageRepository;
    private final ProductService productService;
    private final ObjectMapper objectMapper;

    public AdminProductController(ProductRepository productRepository,
                                  CategoryRepository categoryRepository,
                                  ProductImageRepository productImageRepository,
                                  ProductService productService,
                                  ObjectMapper objectMapper) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.productImageRepository = productImageRepository;
        this.productService = productService;
        this.objectMapper = objectMapper;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String productType,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String status) {
        PageRequest pageReq = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        Specification<Product> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (keyword != null && !keyword.isBlank()) {
                String like = "%" + keyword.trim() + "%";
                predicates.add(cb.or(
                        cb.like(root.get("name"), like),
                        cb.like(root.get("ipSeries"), like)
                ));
            }
            if (productType != null && !productType.isBlank()) {
                predicates.add(cb.equal(root.get("productType"), ProductType.valueOf(productType.trim().toUpperCase())));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), Objects.requireNonNull(categoryId)));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), ProductStatus.valueOf(status.trim().toUpperCase())));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<Product> result = productRepository.findAll(specification, pageReq);
        List<ProductItemResponse> content = result.getContent().stream().map(productService::toItem).toList();
        Map<String, Object> data = Map.of(
                "content", content,
                "totalElements", result.getTotalElements(),
                "totalPages", result.getTotalPages(),
                "number", result.getNumber()
        );
        return ApiResponse.ok(data);
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductDetailResponse> detail(@PathVariable long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new BizException(4041, "商品不存在"));
        List<String> images = productImageRepository.findByProductIdOrderBySortAscIdAsc(id)
                .stream().map(ProductImage::getImageUrl).toList();
        if (images.isEmpty() && product.getMainImage() != null) {
            images = List.of(product.getMainImage());
        }
        return ApiResponse.ok(new ProductDetailResponse(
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
                productService.parseSpecMeta(product.getSpecMeta()),
                product.getStatus()
        ));
    }

    @PostMapping
    @Transactional
    public ApiResponse<ProductItemResponse> create(@Valid @RequestBody ProductReq req) {
        Category category = categoryRepository.findById(Objects.requireNonNull(req.categoryId()))
                .orElseThrow(() -> new BizException(4040, "分类不存在"));
        Product product = new Product();
        applyProductFields(product, category, req);
        Product saved = productRepository.save(product);
        saveProductImages(saved, req.images(), req.mainImage());
        return ApiResponse.ok(productService.toItem(saved));
    }

    @PutMapping("/{id}")
    @Transactional
    public ApiResponse<ProductItemResponse> update(@PathVariable long id, @Valid @RequestBody ProductReq req) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new BizException(4041, "商品不存在"));
        Category category = categoryRepository.findById(Objects.requireNonNull(req.categoryId()))
                .orElseThrow(() -> new BizException(4040, "分类不存在"));
        applyProductFields(product, category, req);
        Product saved = productRepository.save(product);
        if (req.images() != null) {
            saveProductImages(saved, req.images(), req.mainImage());
        }
        return ApiResponse.ok(productService.toItem(saved));
    }

    @PatchMapping("/{id}/status")
    @Transactional
    public ApiResponse<ProductItemResponse> toggleStatus(@PathVariable long id, @RequestBody Map<String, String> body) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new BizException(4041, "商品不存在"));
        String statusStr = body.get("status");
        ProductStatus next = (statusStr != null && !statusStr.isBlank())
                ? ProductStatus.valueOf(statusStr.trim().toUpperCase())
                : (product.getStatus() == ProductStatus.ON_SALE ? ProductStatus.OFF_SALE : ProductStatus.ON_SALE);
        product.setStatus(next);
        return ApiResponse.ok(productService.toItem(productRepository.save(product)));
    }

    @PatchMapping("/{id}/featured")
    @Transactional
    public ApiResponse<ProductItemResponse> toggleFeatured(@PathVariable long id, @RequestBody Map<String, Boolean> body) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new BizException(4041, "商品不存在"));
        Boolean featured = body.get("isFeatured");
        product.setIsFeatured(featured != null ? featured : !Boolean.TRUE.equals(product.getIsFeatured()));
        return ApiResponse.ok(productService.toItem(productRepository.save(product)));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ApiResponse<Void> delete(@PathVariable long id) {
        productRepository.deleteById(id);
        return ApiResponse.ok(null);
    }

    private void applyProductFields(Product product, Category category, ProductReq req) {
        product.setCategory(category);
        ProductType pt = (req.productType() != null && !req.productType().isBlank())
                ? ProductType.valueOf(req.productType().trim().toUpperCase())
                : category.getProductType();
        product.setProductType(pt);
        DeliveryType dt = (req.deliveryType() != null && !req.deliveryType().isBlank())
                ? DeliveryType.valueOf(req.deliveryType().trim().toUpperCase())
                : (pt == ProductType.GAME ? DeliveryType.DIGITAL : DeliveryType.PHYSICAL);
        product.setDeliveryType(dt);
        product.setIpSeries(req.ipSeries() != null && !req.ipSeries().isBlank() ? req.ipSeries().trim() : "原创企划");
        product.setName(req.name().trim());
        product.setSubtitle(req.subtitle());
        product.setPrice(req.price());
        product.setOriginalPrice(req.originalPrice());
        product.setStock(req.stock() != null ? req.stock() : 0);
        product.setMainImage(req.mainImage());
        product.setDetail(req.detail());
        product.setIsFeatured(Boolean.TRUE.equals(req.isFeatured()));
        if (req.status() != null && !req.status().isBlank()) {
            product.setStatus(ProductStatus.valueOf(req.status().trim().toUpperCase()));
        } else if (product.getStatus() == null) {
            product.setStatus(ProductStatus.ON_SALE);
        }
        if (req.specMeta() != null) {
            try {
                Map<String, String> cleaned = new LinkedHashMap<>();
                req.specMeta().forEach((k, v) -> {
                    if (k != null && !k.isBlank() && v != null && !v.isBlank()) {
                        cleaned.put(k.trim(), v.trim());
                    }
                });
                product.setSpecMeta(objectMapper.writeValueAsString(cleaned));
            } catch (Exception ex) {
                throw new BizException(4001, "商品规格参数格式错误");
            }
        }
    }

    private void saveProductImages(Product product, List<String> images, String mainImage) {
        productImageRepository.deleteByProductId(product.getId());
        List<String> urls = new ArrayList<>();
        if (images != null && !images.isEmpty()) {
            for (String u : images) {
                if (u != null && !u.isBlank()) {
                    urls.add(u.trim());
                }
            }
        }
        if (urls.isEmpty() && mainImage != null && !mainImage.isBlank()) {
            urls.add(mainImage.trim());
        }
        int sort = 1;
        for (String u : urls) {
            ProductImage img = new ProductImage();
            img.setProduct(product);
            img.setImageUrl(u);
            img.setSort(sort++);
            productImageRepository.save(img);
        }
    }

    public record ProductReq(
            @NotNull(message = "分类不能为空") Long categoryId,
            String productType,
            String deliveryType,
            String ipSeries,
            @NotBlank(message = "商品名称不能为空") String name,
            String subtitle,
            @NotNull(message = "价格不能为空") BigDecimal price,
            BigDecimal originalPrice,
            Integer stock,
            String mainImage,
            List<String> images,
            String detail,
            Map<String, String> specMeta,
            Boolean isFeatured,
            String status
    ) {
    }
}
