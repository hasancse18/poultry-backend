package com.poultrysaas.productcategory.controller;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.common.response.ApiResponse;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.productcategory.dto.ProductCategoryCreateRequest;
import com.poultrysaas.productcategory.dto.ProductCategoryResponse;
import com.poultrysaas.productcategory.dto.ProductCategoryUpdateRequest;
import com.poultrysaas.productcategory.service.ProductCategoryService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/product-categories")
public class ProductCategoryController {

    private final ProductCategoryService categoryService;

    public ProductCategoryController(ProductCategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @PostMapping
    @PreAuthorize("@authorizationService.canManageProducts()")
    public ApiResponse<ProductCategoryResponse> create(@Valid @RequestBody ProductCategoryCreateRequest request) {
        return ApiResponse.ok("Product category created", categoryService.create(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER','FARMER')")
    public ApiResponse<PageResponse<ProductCategoryResponse>> list(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Status status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ApiResponse.ok(categoryService.list(search, status, page, size, sort));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER','FARMER')")
    public ApiResponse<ProductCategoryResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(categoryService.get(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@authorizationService.canManageProducts()")
    public ApiResponse<ProductCategoryResponse> update(@PathVariable Long id,
                                                       @Valid @RequestBody ProductCategoryUpdateRequest request) {
        return ApiResponse.ok("Product category updated", categoryService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@authorizationService.canManageProducts()")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return ApiResponse.ok("Product category deactivated", null);
    }
}
