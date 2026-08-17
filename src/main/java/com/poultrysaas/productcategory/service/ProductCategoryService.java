package com.poultrysaas.productcategory.service;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.common.exception.BusinessException;
import com.poultrysaas.common.exception.ResourceNotFoundException;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.common.security.TenantAccessService;
import com.poultrysaas.common.util.PageRequestBuilder;
import com.poultrysaas.productcategory.StandardCategory;
import com.poultrysaas.productcategory.dto.ProductCategoryCreateRequest;
import com.poultrysaas.productcategory.dto.ProductCategoryResponse;
import com.poultrysaas.productcategory.dto.ProductCategoryUpdateRequest;
import com.poultrysaas.productcategory.entity.ProductCategory;
import com.poultrysaas.productcategory.mapper.ProductCategoryMapper;
import com.poultrysaas.productcategory.repository.ProductCategoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductCategoryService {

    private final ProductCategoryRepository categoryRepository;
    private final ProductCategoryMapper mapper;
    private final TenantAccessService tenantAccessService;

    public ProductCategoryService(ProductCategoryRepository categoryRepository, ProductCategoryMapper mapper,
                                  TenantAccessService tenantAccessService) {
        this.categoryRepository = categoryRepository;
        this.mapper = mapper;
        this.tenantAccessService = tenantAccessService;
    }

    @Transactional
    public ProductCategoryResponse create(ProductCategoryCreateRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        validateCodeUnique(organizationId, request.code(), null);
        ProductCategory category = mapper.toEntity(request);
        category.setOrganizationId(organizationId);
        category.setStatus(Status.ACTIVE);
        return mapper.toResponse(categoryRepository.save(category));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductCategoryResponse> list(String search, Status status, int page, int size, String sort) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "name,asc");
        String safeSearch = search == null ? "" : search;
        Page<ProductCategory> result = categoryRepository.searchByOrganization(
                organizationId, safeSearch, status, pageable);
        return PageResponse.of(result.map(mapper::toResponse));
    }

    @Transactional(readOnly = true)
    public ProductCategoryResponse get(Long id) {
        return mapper.toResponse(findScoped(id));
    }

    @Transactional
    public ProductCategoryResponse update(Long id, ProductCategoryUpdateRequest request) {
        ProductCategory category = findScoped(id);
        validateCodeUnique(category.getOrganizationId(), request.code(), id);
        mapper.update(category, request);
        return mapper.toResponse(category);
    }

    @Transactional
    public void delete(Long id) {
        ProductCategory category = findScoped(id);
        category.setStatus(Status.INACTIVE);
    }

    /**
     * Seeds the standard categories (CHICK, FEED, MEDICINE, VACCINE, EQUIPMENT,
     * OTHER) for a newly created organization. Safe to call repeatedly.
     */
    @Transactional
    public void seedStandardCategories(Long organizationId) {
        if (organizationId == null) {
            return;
        }
        for (StandardCategory standard : StandardCategory.values()) {
            if (categoryRepository.existsByOrganizationIdAndCode(organizationId, standard.name())) {
                continue;
            }
            ProductCategory category = new ProductCategory();
            category.setOrganizationId(organizationId);
            category.setName(standard.name());
            category.setCode(standard.name());
            category.setStatus(Status.ACTIVE);
            categoryRepository.save(category);
        }
    }

    private ProductCategory findScoped(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        return categoryRepository.findByOrganizationIdAndId(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Product category not found"));
    }

    private void validateCodeUnique(Long organizationId, String code, Long id) {
        if (code == null || code.isBlank()) {
            return;
        }
        boolean duplicate = id == null
                ? categoryRepository.existsByOrganizationIdAndCode(organizationId, code)
                : categoryRepository.existsByOrganizationIdAndCodeAndIdNot(organizationId, code, id);
        if (duplicate) {
            throw new BusinessException("Category code already exists in this organization");
        }
    }
}
