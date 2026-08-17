package com.poultrysaas.dealer.service;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.common.exception.BusinessException;
import com.poultrysaas.common.exception.ResourceNotFoundException;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.common.security.SecurityUtils;
import com.poultrysaas.common.security.TenantAccessService;
import com.poultrysaas.common.util.PageRequestBuilder;
import com.poultrysaas.dealer.dto.DealerCreateRequest;
import com.poultrysaas.dealer.dto.DealerResponse;
import com.poultrysaas.dealer.dto.DealerUpdateRequest;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.dealer.mapper.DealerMapper;
import com.poultrysaas.dealer.repository.DealerRepository;
import com.poultrysaas.organization.entity.OrganizationType;
import com.poultrysaas.organization.repository.OrganizationRepository;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DealerService {

    private final DealerRepository dealerRepository;
    private final OrganizationRepository organizationRepository;
    private final DealerMapper mapper;
    private final TenantAccessService tenantAccessService;

    public DealerService(DealerRepository dealerRepository, OrganizationRepository organizationRepository,
                         DealerMapper mapper, TenantAccessService tenantAccessService) {
        this.dealerRepository = dealerRepository;
        this.organizationRepository = organizationRepository;
        this.mapper = mapper;
        this.tenantAccessService = tenantAccessService;
    }

    @Transactional
    public DealerResponse create(DealerCreateRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        if (isDealerOrganization(organizationId) && dealerRepository.existsByOrganizationId(organizationId)) {
            throw new BusinessException("A DEALER organization can only have one dealer profile");
        }
        validateNidUnique(organizationId, request.nid(), null);
        Dealer dealer = mapper.toEntity(request);
        dealer.setOrganizationId(organizationId);
        dealer.setStatus(Status.ACTIVE);
        return mapper.toResponse(dealerRepository.save(dealer));
    }

    @Transactional(readOnly = true)
    public PageResponse<DealerResponse> list(String search, Status status, int page, int size, String sort) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "id,desc");
        String safeSearch = search == null ? "" : search;

        Long dealerId = SecurityUtils.currentPrincipal()
                .map(principal -> principal.getDealerId()).orElse(null);
        if (dealerId != null) {
            return dealerScopedPage(organizationId, dealerId, pageable);
        }
        Page<Dealer> result = dealerRepository.searchByOrganization(organizationId, safeSearch, status, pageable);
        return PageResponse.of(result.map(mapper::toResponse));
    }

    @Transactional(readOnly = true)
    public DealerResponse get(Long id) {
        Dealer dealer = findScoped(id);
        tenantAccessService.assertDealerAccess(dealer.getId());
        return mapper.toResponse(dealer);
    }

    @Transactional
    public DealerResponse update(Long id, DealerUpdateRequest request) {
        Dealer dealer = findScoped(id);
        tenantAccessService.assertDealerAccess(dealer.getId());
        validateNidUnique(dealer.getOrganizationId(), request.nid(), id);
        mapper.update(dealer, request);
        return mapper.toResponse(dealer);
    }

    @Transactional
    public void delete(Long id) {
        Dealer dealer = findScoped(id);
        tenantAccessService.assertDealerAccess(dealer.getId());
        dealer.setStatus(Status.INACTIVE);
    }

    private boolean isDealerOrganization(Long organizationId) {
        return organizationRepository.findTypeById(organizationId)
                .map(type -> type == OrganizationType.DEALER)
                .orElse(false);
    }

    private Dealer findScoped(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        return dealerRepository.findByOrganizationIdAndId(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Dealer not found"));
    }

    private void validateNidUnique(Long organizationId, String nid, Long id) {
        if (nid == null || nid.isBlank()) {
            return;
        }
        boolean duplicate = id == null
                ? dealerRepository.existsByOrganizationIdAndNid(organizationId, nid)
                : dealerRepository.existsByOrganizationIdAndNidAndIdNot(organizationId, nid, id);
        if (duplicate) {
            throw new BusinessException("NID already exists in this organization");
        }
    }

    private PageResponse<DealerResponse> dealerScopedPage(Long organizationId, Long dealerId, Pageable pageable) {
        List<Dealer> dealers = dealerRepository.findByOrganizationIdAndId(organizationId, dealerId).stream().toList();
        Page<Dealer> result = new PageImpl<>(dealers, pageable, dealers.size());
        return PageResponse.of(result.map(mapper::toResponse));
    }
}
