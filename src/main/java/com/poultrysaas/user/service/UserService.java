package com.poultrysaas.user.service;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.common.exception.BusinessException;
import com.poultrysaas.common.exception.ForbiddenException;
import com.poultrysaas.common.exception.ResourceNotFoundException;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.common.security.SecurityUtils;
import com.poultrysaas.common.security.TenantAccessService;
import com.poultrysaas.common.util.PageRequestBuilder;
import com.poultrysaas.dealer.repository.DealerRepository;
import com.poultrysaas.farmer.repository.FarmerRepository;
import com.poultrysaas.user.dto.PasswordResetRequest;
import com.poultrysaas.user.dto.UserCreateRequest;
import com.poultrysaas.user.dto.UserResponse;
import com.poultrysaas.user.dto.UserUpdateRequest;
import com.poultrysaas.user.entity.Role;
import com.poultrysaas.user.entity.User;
import com.poultrysaas.user.mapper.UserMapper;
import com.poultrysaas.user.repository.RoleRepository;
import com.poultrysaas.user.repository.UserRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private static final String SUPER_ADMIN_ROLE = "SUPER_ADMIN";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DealerRepository dealerRepository;
    private final FarmerRepository farmerRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper mapper;
    private final TenantAccessService tenantAccessService;

    public UserService(UserRepository userRepository, RoleRepository roleRepository,
                       DealerRepository dealerRepository, FarmerRepository farmerRepository,
                       PasswordEncoder passwordEncoder, UserMapper mapper,
                       TenantAccessService tenantAccessService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.dealerRepository = dealerRepository;
        this.farmerRepository = farmerRepository;
        this.passwordEncoder = passwordEncoder;
        this.mapper = mapper;
        this.tenantAccessService = tenantAccessService;
    }

    @Transactional
    public UserResponse create(UserCreateRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();

        if (userRepository.existsByUsername(request.username())) {
            throw new BusinessException("Username already exists");
        }
        if (request.dealerId() != null && request.farmerId() != null) {
            throw new BusinessException("A user cannot be linked to both a dealer and a farmer");
        }
        validateScopeLinks(organizationId, request.dealerId(), request.farmerId());

        User user = new User();
        user.setUsername(request.username());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName());
        user.setEmail(request.email());
        user.setPhone(request.phone());
        user.setOrganizationId(organizationId);
        user.setDealerId(request.dealerId());
        user.setFarmerId(request.farmerId());
        user.setStatus(Status.ACTIVE);
        user.setRoles(resolveRoles(request.roles()));
        return mapper.toResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(Long organizationId, String search, int page, int size, String sort) {
        Long effectiveOrgId = SecurityUtils.isSuperAdmin() ? organizationId : tenantAccessService.requiredOrganizationId();
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "id,asc");
        String safeSearch = search == null ? "" : search;
        if (effectiveOrgId != null) {
            return PageResponse.of(
                    userRepository.searchByOrganization(effectiveOrgId, safeSearch, pageable).map(mapper::toResponse));
        } else {
            return PageResponse.of(
                    userRepository.findAll(pageable).map(mapper::toResponse));
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(String search, int page, int size, String sort) {
        return list(null, search, page, size, sort);
    }

    @Transactional(readOnly = true)
    public UserResponse get(Long id) {
        return mapper.toResponse(findScoped(id));
    }

    @Transactional
    public UserResponse update(Long id, UserUpdateRequest request) {
        User user = findScoped(id);
        user.setFullName(request.fullName());
        user.setEmail(request.email());
        user.setPhone(request.phone());
        user.setRoles(resolveRoles(request.roles()));
        user.setStatus(request.status());
        return mapper.toResponse(user);
    }

    @Transactional
    public void delete(Long id) {
        User user = findScoped(id);
        user.setStatus(Status.INACTIVE);
    }

    @Transactional
    public void resetPassword(Long id, PasswordResetRequest request) {
        User user = findScoped(id);
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    private User findScoped(Long id) {
        if (SecurityUtils.isSuperAdmin()) {
            return userRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        }
        Long organizationId = tenantAccessService.requiredOrganizationId();
        return userRepository.findByOrganizationIdAndId(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private Set<Role> resolveRoles(Set<String> roleNames) {
        if (roleNames.contains(SUPER_ADMIN_ROLE)) {
            throw new ForbiddenException("SUPER_ADMIN role cannot be assigned by organization users");
        }
        if (roleNames.contains("DEALER")) {
            throw new BusinessException("Dealers must be registered from the Dealers menu");
        }
        if (roleNames.contains("FARMER")) {
            throw new BusinessException("Farmers must be registered from the Farmers menu");
        }
        List<Role> roles = roleRepository.findAllByNameIn(roleNames);
        if (roles.size() != roleNames.size()) {
            throw new BusinessException("One or more roles do not exist");
        }
        return new HashSet<>(roles);
    }

    private void validateScopeLinks(Long organizationId, Long dealerId, Long farmerId) {
        if (dealerId != null && !dealerRepository.existsByOrganizationIdAndId(organizationId, dealerId)) {
            throw new BusinessException("Dealer does not exist in this organization");
        }
        if (farmerId != null && !farmerRepository.existsByOrganizationIdAndId(organizationId, farmerId)) {
            throw new BusinessException("Farmer does not exist in this organization");
        }
    }
}
