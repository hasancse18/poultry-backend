package com.poultrysaas.product.mapper;

import com.poultrysaas.product.dto.ProductCreateRequest;
import com.poultrysaas.product.dto.ProductResponse;
import com.poultrysaas.product.dto.ProductUpdateRequest;
import com.poultrysaas.product.entity.Product;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    public Product toEntity(ProductCreateRequest request) {
        Product product = new Product();
        apply(request.categoryId(), request.name(), request.sku(), request.unit(),
                request.purchasePrice(), request.sellingPrice(), product);
        return product;
    }

    public void update(Product product, ProductUpdateRequest request) {
        apply(request.categoryId(), request.name(), request.sku(), request.unit(),
                request.purchasePrice(), request.sellingPrice(), product);
        product.setStatus(request.status());
    }

    private void apply(Long categoryId, String name, String sku, String unit,
                       java.math.BigDecimal purchasePrice, java.math.BigDecimal sellingPrice, Product product) {
        product.setCategoryId(categoryId);
        product.setName(name);
        product.setSku(sku);
        product.setUnit(unit);
        product.setPurchasePrice(purchasePrice);
        product.setSellingPrice(sellingPrice);
    }

    public ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getOrganizationId(),
                product.getCategoryId(),
                product.getName(),
                product.getSku(),
                product.getUnit(),
                product.getPurchasePrice(),
                product.getSellingPrice(),
                product.getStatus(),
                product.getCreatedAt(),
                product.getUpdatedAt());
    }
}
