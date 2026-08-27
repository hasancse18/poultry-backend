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
import com.poultrysaas.user.entity.Role;
import com.poultrysaas.user.entity.User;
import com.poultrysaas.user.repository.RoleRepository;
import com.poultrysaas.user.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DealerService {

    private final DealerRepository dealerRepository;
    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final DealerMapper mapper;
    private final TenantAccessService tenantAccessService;

    public DealerService(DealerRepository dealerRepository,
                         OrganizationRepository organizationRepository,
                         UserRepository userRepository,
                         RoleRepository roleRepository,
                         PasswordEncoder passwordEncoder,
                         DealerMapper mapper,
                         TenantAccessService tenantAccessService) {
        this.dealerRepository = dealerRepository;
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.mapper = mapper;
        this.tenantAccessService = tenantAccessService;
    }

    @Transactional
    public DealerResponse create(DealerCreateRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        if (isDealerOrganization(organizationId) && dealerRepository.existsByOrganizationId(organizationId)) {
            throw new BusinessException("A DEALER organization can only have one dealer profile");
        }

        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw new BusinessException("Username already exists");
        }

        validateNidUnique(organizationId, request.nid(), null);

        // 1. Create and persist Dealer entity
        Dealer dealer = mapper.toEntity(request);
        dealer.setOrganizationId(organizationId);
        dealer.setStatus(Status.ACTIVE);
        Dealer savedDealer = dealerRepository.save(dealer);

        // 2. Create and persist linked login User entity
        Role dealerRole = roleRepository.findByName("DEALER")
                .orElseThrow(() -> new BusinessException("DEALER role not found in system"));

        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.name());
        user.setEmail(request.email() != null && !request.email().isBlank() ? request.email().trim() : null);
        user.setPhone(request.phone() != null && !request.phone().isBlank() ? request.phone().trim() : null);
        user.setOrganizationId(organizationId);
        user.setDealerId(savedDealer.getId());
        user.setStatus(Status.ACTIVE);
        user.setRoles(Set.of(dealerRole));
        User savedUser = userRepository.save(user);

        return mapper.toResponse(savedDealer, savedUser);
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
        return PageResponse.of(result.map(dealer -> {
            User user = userRepository.findByOrganizationIdAndDealerId(organizationId, dealer.getId()).orElse(null);
            return mapper.toResponse(dealer, user);
        }));
    }

    @Transactional(readOnly = true)
    public DealerResponse get(Long id) {
        Dealer dealer = findScoped(id);
        tenantAccessService.assertDealerAccess(dealer.getId());
        User user = userRepository.findByOrganizationIdAndDealerId(dealer.getOrganizationId(), dealer.getId()).orElse(null);
        return mapper.toResponse(dealer, user);
    }

    @Transactional
    public DealerResponse update(Long id, DealerUpdateRequest request) {
        Dealer dealer = findScoped(id);
        tenantAccessService.assertDealerAccess(dealer.getId());
        validateNidUnique(dealer.getOrganizationId(), request.nid(), id);
        mapper.update(dealer, request);

        // Update linked user if present
        Optional<User> userOpt = userRepository.findByOrganizationIdAndDealerId(dealer.getOrganizationId(), dealer.getId());
        User updatedUser = null;
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            user.setFullName(request.name());
            if (request.email() != null) {
                user.setEmail(request.email().isBlank() ? null : request.email().trim());
            }
            if (request.phone() != null) {
                user.setPhone(request.phone().isBlank() ? null : request.phone().trim());
            }
            user.setStatus(request.status());
            if (request.newPassword() != null && !request.newPassword().isBlank()) {
                user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
            }
            updatedUser = userRepository.save(user);
        }

        return mapper.toResponse(dealer, updatedUser);
    }

    @Transactional
    public void delete(Long id) {
        Dealer dealer = findScoped(id);
        tenantAccessService.assertDealerAccess(dealer.getId());
        dealer.setStatus(Status.INACTIVE);

        // Deactivate linked user login
        userRepository.findByOrganizationIdAndDealerId(dealer.getOrganizationId(), dealer.getId())
                .ifPresent(u -> u.setStatus(Status.INACTIVE));
    }

    private boolean isDealerOrganization(Long organizationId) {
        return organizationRepository.findTypeById(organizationId)
                .map(type -> type == OrganizationType.DEALER)
                .orElse(false);
    }

    private Dealer findScoped(Long id) {
        if (SecurityUtils.isSuperAdmin()) {
            return dealerRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Dealer not found"));
        }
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
        return PageResponse.of(result.map(dealer -> {
            User user = userRepository.findByOrganizationIdAndDealerId(organizationId, dealer.getId()).orElse(null);
            return mapper.toResponse(dealer, user);
        }));
    }
}
