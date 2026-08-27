package com.poultrysaas.farmer.service;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.common.exception.BusinessException;
import com.poultrysaas.common.exception.ForbiddenException;
import com.poultrysaas.common.exception.ResourceNotFoundException;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.common.security.SecurityUtils;
import com.poultrysaas.common.security.TenantAccessService;
import com.poultrysaas.common.util.PageRequestBuilder;
import com.poultrysaas.dealer.repository.DealerRepository;
import com.poultrysaas.farmer.dto.FarmerCreateRequest;
import com.poultrysaas.farmer.dto.FarmerResponse;
import com.poultrysaas.farmer.dto.FarmerUpdateRequest;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.farmer.mapper.FarmerMapper;
import com.poultrysaas.farmer.repository.FarmerRepository;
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
public class FarmerService {

    private final FarmerRepository farmerRepository;
    private final DealerRepository dealerRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final FarmerMapper mapper;
    private final TenantAccessService tenantAccessService;

    public FarmerService(FarmerRepository farmerRepository,
                         DealerRepository dealerRepository,
                         UserRepository userRepository,
                         RoleRepository roleRepository,
                         PasswordEncoder passwordEncoder,
                         FarmerMapper mapper,
                         TenantAccessService tenantAccessService) {
        this.farmerRepository = farmerRepository;
        this.dealerRepository = dealerRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.mapper = mapper;
        this.tenantAccessService = tenantAccessService;
    }

    @Transactional
    public FarmerResponse create(FarmerCreateRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        assertOwnDealerForScopedUser(request.dealerId());
        validateDealerInOrganization(organizationId, request.dealerId());

        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw new BusinessException("Username already exists");
        }

        validateNidUnique(organizationId, request.nid(), null);

        // 1. Create and persist Farmer entity
        Farmer farmer = mapper.toEntity(request);
        farmer.setOrganizationId(organizationId);
        farmer.setStatus(Status.ACTIVE);
        Farmer savedFarmer = farmerRepository.save(farmer);

        // 2. Create and persist linked login User entity
        Role farmerRole = roleRepository.findByName("FARMER")
                .orElseThrow(() -> new BusinessException("FARMER role not found in system"));

        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.name());
        user.setEmail(request.email() != null && !request.email().isBlank() ? request.email().trim() : null);
        user.setPhone(request.phone() != null && !request.phone().isBlank() ? request.phone().trim() : null);
        user.setOrganizationId(organizationId);
        user.setFarmerId(savedFarmer.getId());
        user.setStatus(Status.ACTIVE);
        user.setRoles(Set.of(farmerRole));
        User savedUser = userRepository.save(user);

        return mapper.toResponse(savedFarmer, savedUser);
    }

    @Transactional(readOnly = true)
    public PageResponse<FarmerResponse> list(Long dealerId, String search, Status status, int page, int size,
                                             String sort) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "id,desc");
        String safeSearch = search == null ? "" : search;

        Long scopedDealerId = SecurityUtils.currentPrincipal()
                .map(principal -> principal.getDealerId()).orElse(null);
        Long scopedFarmerId = SecurityUtils.currentPrincipal()
                .map(principal -> principal.getFarmerId()).orElse(null);

        if (scopedFarmerId != null) {
            return farmerScopedPage(organizationId, scopedFarmerId, pageable);
        }
        Long effectiveDealerId = scopedDealerId != null ? scopedDealerId : dealerId;
        Page<Farmer> result = farmerRepository.searchByOrganization(
                organizationId, effectiveDealerId, safeSearch, status, pageable);
        return PageResponse.of(result.map(farmer -> {
            User user = userRepository.findByOrganizationIdAndFarmerId(organizationId, farmer.getId()).orElse(null);
            return mapper.toResponse(farmer, user);
        }));
    }

    @Transactional(readOnly = true)
    public FarmerResponse get(Long id) {
        Farmer farmer = findScoped(id);
        tenantAccessService.assertFarmerAccess(farmer.getId(), farmer.getDealerId());
        User user = userRepository.findByOrganizationIdAndFarmerId(farmer.getOrganizationId(), farmer.getId()).orElse(null);
        return mapper.toResponse(farmer, user);
    }

    @Transactional
    public FarmerResponse update(Long id, FarmerUpdateRequest request) {
        Farmer farmer = findScoped(id);
        tenantAccessService.assertFarmerAccess(farmer.getId(), farmer.getDealerId());
        Long organizationId = farmer.getOrganizationId();
        assertOwnDealerForScopedUser(request.dealerId());
        validateDealerInOrganization(organizationId, request.dealerId());
        validateNidUnique(organizationId, request.nid(), id);
        mapper.update(farmer, request);

        // Update linked user if present
        Optional<User> userOpt = userRepository.findByOrganizationIdAndFarmerId(farmer.getOrganizationId(), farmer.getId());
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

        return mapper.toResponse(farmer, updatedUser);
    }

    @Transactional
    public void delete(Long id) {
        Farmer farmer = findScoped(id);
        tenantAccessService.assertFarmerAccess(farmer.getId(), farmer.getDealerId());
        farmer.setStatus(Status.INACTIVE);

        // Deactivate linked user login
        userRepository.findByOrganizationIdAndFarmerId(farmer.getOrganizationId(), farmer.getId())
                .ifPresent(u -> u.setStatus(Status.INACTIVE));
    }

    private Farmer findScoped(Long id) {
        if (SecurityUtils.isSuperAdmin()) {
            return farmerRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Farmer not found"));
        }
        Long organizationId = tenantAccessService.requiredOrganizationId();
        return farmerRepository.findByOrganizationIdAndId(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer not found"));
    }

    private void assertOwnDealerForScopedUser(Long dealerId) {
        Long scopedDealerId = SecurityUtils.currentPrincipal()
                .map(principal -> principal.getDealerId()).orElse(null);
        if (scopedDealerId != null && !scopedDealerId.equals(dealerId)) {
            throw new ForbiddenException("You can only manage farmers for your own dealer");
        }
    }

    private void validateDealerInOrganization(Long organizationId, Long dealerId) {
        if (dealerId == null) {
            return;
        }
        if (!dealerRepository.existsByOrganizationIdAndId(organizationId, dealerId)) {
            throw new BusinessException("Dealer does not exist in this organization");
        }
    }

    private void validateNidUnique(Long organizationId, String nid, Long id) {
        if (nid == null || nid.isBlank()) {
            return;
        }
        boolean duplicate = id == null
                ? farmerRepository.existsByOrganizationIdAndNid(organizationId, nid)
                : farmerRepository.existsByOrganizationIdAndNidAndIdNot(organizationId, nid, id);
        if (duplicate) {
            throw new BusinessException("NID already exists in this organization");
        }
    }

    private PageResponse<FarmerResponse> farmerScopedPage(Long organizationId, Long farmerId, Pageable pageable) {
        List<Farmer> farmers = farmerRepository.findByOrganizationIdAndId(organizationId, farmerId).stream().toList();
        Page<Farmer> result = new PageImpl<>(farmers, pageable, farmers.size());
        return PageResponse.of(result.map(farmer -> {
            User user = userRepository.findByOrganizationIdAndFarmerId(organizationId, farmer.getId()).orElse(null);
            return mapper.toResponse(farmer, user);
        }));
    }
}
