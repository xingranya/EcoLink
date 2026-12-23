package com.sakuramall.server.controller.admin;

import com.sakuramall.server.common.ApiResponse;
import com.sakuramall.server.domain.Category;
import com.sakuramall.server.domain.enums.ProductType;
import com.sakuramall.server.exception.BizException;
import com.sakuramall.server.repository.CategoryRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 后台分类管理接口
 */
@RestController
@RequestMapping("/api/v1/admin/categories")
public class AdminCategoryController {
    private final CategoryRepository categoryRepository;

    public AdminCategoryController(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @GetMapping
    public ApiResponse<List<Category>> list() {
        return ApiResponse.ok(categoryRepository.findAllByOrderBySortAscIdAsc());
    }

    @PostMapping
    public ApiResponse<Category> create(@Valid @RequestBody CategoryReq req) {
        Category cat = new Category();
        cat.setName(req.name().trim());
        cat.setProductType(req.productType() != null && !req.productType().isBlank()
                ? ProductType.valueOf(req.productType().trim().toUpperCase())
                : ProductType.MERCH);
        cat.setSort(req.sort() != null ? req.sort() : 0);
        cat.setEnabled(req.enabled() != null ? req.enabled() : true);
        return ApiResponse.ok(categoryRepository.save(cat));
    }

    @PutMapping("/{id}")
    public ApiResponse<Category> update(@PathVariable long id, @Valid @RequestBody CategoryReq req) {
        Category cat = categoryRepository.findById(id)
                .orElseThrow(() -> new BizException(4040, "分类不存在"));
        cat.setName(req.name().trim());
        if (req.productType() != null && !req.productType().isBlank()) {
            cat.setProductType(ProductType.valueOf(req.productType().trim().toUpperCase()));
        }
        if (req.sort() != null) cat.setSort(req.sort());
        if (req.enabled() != null) cat.setEnabled(req.enabled());
        return ApiResponse.ok(categoryRepository.save(cat));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable long id) {
        categoryRepository.deleteById(id);
        return ApiResponse.ok(null);
    }

    public record CategoryReq(
            @NotBlank(message = "分类名称不能为空") String name,
            String productType,
            Integer sort,
            Boolean enabled
    ) {
    }
}
