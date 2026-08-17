package com.poultrysaas.product.controller;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.common.response.ApiResponse;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.product.dto.ProductCreateRequest;
import com.poultrysaas.product.dto.ProductResponse;
import com.poultrysaas.product.dto.ProductUpdateRequest;
import com.poultrysaas.product.service.ProductService;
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
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    @PreAuthorize("@authorizationService.canManageProducts()")
    public ApiResponse<ProductResponse> create(@Valid @RequestBody ProductCreateRequest request) {
        return ApiResponse.ok("Product created", productService.create(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER','FARMER')")
    public ApiResponse<PageResponse<ProductResponse>> list(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Status status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ApiResponse.ok(productService.list(categoryId, search, status, page, size, sort));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER','FARMER')")
    public ApiResponse<ProductResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(productService.get(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@authorizationService.canManageProducts()")
    public ApiResponse<ProductResponse> update(@PathVariable Long id,
                                               @Valid @RequestBody ProductUpdateRequest request) {
        return ApiResponse.ok("Product updated", productService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@authorizationService.canManageProducts()")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        productService.delete(id);
        return ApiResponse.ok("Product deactivated", null);
    }
}
