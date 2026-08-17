package com.poultrysaas.product.service;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.common.exception.BusinessException;
import com.poultrysaas.common.exception.ResourceNotFoundException;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.common.security.TenantAccessService;
import com.poultrysaas.common.util.PageRequestBuilder;
import com.poultrysaas.product.dto.ProductCreateRequest;
import com.poultrysaas.product.dto.ProductResponse;
import com.poultrysaas.product.dto.ProductUpdateRequest;
import com.poultrysaas.product.entity.Product;
import com.poultrysaas.product.mapper.ProductMapper;
import com.poultrysaas.product.repository.ProductRepository;
import com.poultrysaas.productcategory.repository.ProductCategoryRepository;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductCategoryRepository categoryRepository;
    private final ProductMapper mapper;
    private final TenantAccessService tenantAccessService;

    public ProductService(ProductRepository productRepository, ProductCategoryRepository categoryRepository,
                          ProductMapper mapper, TenantAccessService tenantAccessService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.mapper = mapper;
        this.tenantAccessService = tenantAccessService;
    }

    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        String sku = normalizeSku(request.sku());
        validateCategoryInOrganization(organizationId, request.categoryId());
        validateSkuUnique(organizationId, sku, null);

        Product product = mapper.toEntity(request);
        product.setSku(sku);
        product.setOrganizationId(organizationId);
        product.setStatus(Status.ACTIVE);
        return mapper.toResponse(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> list(Long categoryId, String search, Status status, int page, int size,
                                              String sort) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "name,asc");
        String safeSearch = search == null ? "" : search;
        Page<Product> result = productRepository.searchByOrganization(
                organizationId, categoryId, safeSearch, status, pageable);
        return PageResponse.of(result.map(mapper::toResponse));
    }

    @Transactional(readOnly = true)
    public ProductResponse get(Long id) {
        return mapper.toResponse(findScoped(id));
    }

    @Transactional
    public ProductResponse update(Long id, ProductUpdateRequest request) {
        Product product = findScoped(id);
        String sku = normalizeSku(request.sku());
        validateCategoryInOrganization(product.getOrganizationId(), request.categoryId());
        validateSkuUnique(product.getOrganizationId(), sku, id);
        mapper.update(product, request);
        product.setSku(sku);
        return mapper.toResponse(product);
    }

    @Transactional
    public void delete(Long id) {
        Product product = findScoped(id);
        product.setStatus(Status.INACTIVE);
    }

    private Product findScoped(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        return productRepository.findByOrganizationIdAndId(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    private void validateCategoryInOrganization(Long organizationId, Long categoryId) {
        if (categoryId == null) {
            return;
        }
        if (!categoryRepository.existsByOrganizationIdAndId(organizationId, categoryId)) {
            throw new BusinessException("Product category does not exist in this organization");
        }
    }

    private void validateSkuUnique(Long organizationId, String sku, Long id) {
        boolean duplicate = id == null
                ? productRepository.existsByOrganizationIdAndSku(organizationId, sku)
                : productRepository.existsByOrganizationIdAndSkuAndIdNot(organizationId, sku, id);
        if (duplicate) {
            throw new BusinessException("SKU already exists in this organization");
        }
    }

    private String normalizeSku(String sku) {
        return sku == null ? null : sku.trim().toUpperCase(Locale.ROOT);
    }
}
