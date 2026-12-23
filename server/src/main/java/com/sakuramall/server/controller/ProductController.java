package com.sakuramall.server.controller;

import com.sakuramall.server.common.ApiResponse;
import com.sakuramall.server.common.PageResult;
import com.sakuramall.server.dto.product.CategoryResponse;
import com.sakuramall.server.dto.product.ProductDetailResponse;
import com.sakuramall.server.dto.product.ProductItemResponse;
import com.sakuramall.server.service.ProductService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ProductController {
    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/categories")
    public ApiResponse<List<CategoryResponse>> categories(@RequestParam(required = false) String productType) {
        return ApiResponse.ok(productService.categories(productType));
    }

    @GetMapping("/products/ips")
    public ApiResponse<List<String>> ipSeries() {
        return ApiResponse.ok(productService.listIpSeries());
    }

    @GetMapping("/products")
    public ApiResponse<PageResult<ProductItemResponse>> products(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String productType,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String ipSeries,
            @RequestParam(required = false) String deliveryType,
            @RequestParam(required = false) Boolean featured,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "comprehensive") String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ApiResponse.ok(productService.listProducts(
                keyword, productType, categoryId, ipSeries, deliveryType, featured, minPrice, maxPrice, sort, page, size
        ));
    }

    @GetMapping("/products/{id}")
    public ApiResponse<ProductDetailResponse> detail(@PathVariable Long id) {
        return ApiResponse.ok(productService.productDetail(id));
    }
}
