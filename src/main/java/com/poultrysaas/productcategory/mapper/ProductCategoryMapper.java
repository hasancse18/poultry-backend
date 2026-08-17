package com.poultrysaas.productcategory.mapper;

import com.poultrysaas.productcategory.dto.ProductCategoryCreateRequest;
import com.poultrysaas.productcategory.dto.ProductCategoryResponse;
import com.poultrysaas.productcategory.dto.ProductCategoryUpdateRequest;
import com.poultrysaas.productcategory.entity.ProductCategory;
import org.springframework.stereotype.Component;

@Component
public class ProductCategoryMapper {

    public ProductCategory toEntity(ProductCategoryCreateRequest request) {
        ProductCategory category = new ProductCategory();
        apply(request.name(), request.code(), category);
        return category;
    }

    public void update(ProductCategory category, ProductCategoryUpdateRequest request) {
        apply(request.name(), request.code(), category);
        category.setStatus(request.status());
    }

    private void apply(String name, String code, ProductCategory category) {
        category.setName(name);
        category.setCode(code);
    }

    public ProductCategoryResponse toResponse(ProductCategory category) {
        return new ProductCategoryResponse(
                category.getId(),
                category.getOrganizationId(),
                category.getName(),
                category.getCode(),
                category.getStatus(),
                category.getCreatedAt(),
                category.getUpdatedAt());
    }
}
