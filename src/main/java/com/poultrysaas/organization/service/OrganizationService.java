package com.poultrysaas.organization.service;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.common.exception.BusinessException;
import com.poultrysaas.common.exception.ResourceNotFoundException;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.common.util.PageRequestBuilder;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.dealer.repository.DealerRepository;
import com.poultrysaas.organization.dto.OrganizationCreateRequest;
import com.poultrysaas.organization.dto.OrganizationResponse;
import com.poultrysaas.organization.dto.OrganizationUpdateRequest;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.organization.entity.OrganizationType;
import com.poultrysaas.organization.mapper.OrganizationMapper;
import com.poultrysaas.organization.repository.OrganizationRepository;
import com.poultrysaas.productcategory.service.ProductCategoryService;
import com.poultrysaas.user.entity.Role;
import com.poultrysaas.user.entity.User;
import com.poultrysaas.user.repository.RoleRepository;
import com.poultrysaas.user.repository.UserRepository;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrganizationService {

    private final OrganizationRepository repository;
    private final OrganizationMapper mapper;
    private final ProductCategoryService productCategoryService;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DealerRepository dealerRepository;
    private final PasswordEncoder passwordEncoder;

    public OrganizationService(OrganizationRepository repository,
                               OrganizationMapper mapper,
                               ProductCategoryService productCategoryService,
                               UserRepository userRepository,
                               RoleRepository roleRepository,
                               DealerRepository dealerRepository,
                               PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.mapper = mapper;
        this.productCategoryService = productCategoryService;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.dealerRepository = dealerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public OrganizationResponse create(OrganizationCreateRequest request) {
        if (repository.existsByCode(request.code())) {
            throw new BusinessException("Organization code already exists");
        }

        String adminUsername = request.adminUsername() != null ? request.adminUsername().trim() : null;
        if (adminUsername != null && !adminUsername.isEmpty()) {
            if (userRepository.existsByUsername(adminUsername)) {
                throw new BusinessException("Username already exists");
            }
            if (request.adminPassword() == null || request.adminPassword().isBlank()) {
                throw new BusinessException("adminPassword is required when adminUsername is provided");
            }
        }

        Organization organization = repository.save(mapper.toEntity(request));
        productCategoryService.seedStandardCategories(organization.getId());

        Long adminUserId = null;
        String createdAdminUsername = null;
        Long dealerId = null;

        if (adminUsername != null && !adminUsername.isEmpty()) {
            OrganizationType orgType = organization.getType() != null
                    ? organization.getType()
                    : OrganizationType.POULTRY_COMPANY;

            if (orgType == OrganizationType.DEALER) {
                Dealer dealer = new Dealer();
                dealer.setOrganizationId(organization.getId());
                String dealerName = request.contactName() != null && !request.contactName().isBlank()
                        ? request.contactName().trim()
                        : organization.getName();
                dealer.setName(dealerName);

                String dealerPhone = request.dealerPhone() != null && !request.dealerPhone().isBlank()
                        ? request.dealerPhone().trim()
                        : (request.contactPhone() != null && !request.contactPhone().isBlank()
                                ? request.contactPhone().trim()
                                : (request.adminPhone() != null ? request.adminPhone().trim() : null));
                dealer.setPhone(dealerPhone);
                dealer.setAddress(request.address());
                dealer.setNid(request.dealerNid() != null ? request.dealerNid().trim() : null);
                dealer.setShopName(request.dealerShopName() != null && !request.dealerShopName().isBlank()
                        ? request.dealerShopName().trim()
                        : organization.getName());
                dealer.setCreditLimit(BigDecimal.ZERO);
                dealer.setStatus(Status.ACTIVE);
                Dealer savedDealer = dealerRepository.save(dealer);
                dealerId = savedDealer.getId();

                Set<Role> roles = new HashSet<>(roleRepository.findAllByNameIn(
                        Set.of("ORGANIZATION_ADMIN", "DEALER")));
                User user = new User();
                user.setUsername(adminUsername);
                user.setPasswordHash(passwordEncoder.encode(request.adminPassword()));
                user.setFullName(request.adminFullName() != null && !request.adminFullName().isBlank()
                        ? request.adminFullName().trim()
                        : dealerName);
                user.setEmail(request.adminEmail() != null && !request.adminEmail().isBlank()
                        ? request.adminEmail().trim()
                        : request.contactEmail());
                user.setPhone(request.adminPhone() != null && !request.adminPhone().isBlank()
                        ? request.adminPhone().trim()
                        : dealerPhone);
                user.setOrganizationId(organization.getId());
                user.setDealerId(dealerId);
                user.setStatus(Status.ACTIVE);
                user.setRoles(roles);
                User savedUser = userRepository.save(user);
                adminUserId = savedUser.getId();
                createdAdminUsername = savedUser.getUsername();
            } else {
                Set<Role> roles = new HashSet<>(roleRepository.findAllByNameIn(
                        Set.of("ORGANIZATION_ADMIN")));
                User user = new User();
                user.setUsername(adminUsername);
                user.setPasswordHash(passwordEncoder.encode(request.adminPassword()));
                user.setFullName(request.adminFullName() != null && !request.adminFullName().isBlank()
                        ? request.adminFullName().trim()
                        : (request.contactName() != null && !request.contactName().isBlank()
                                ? request.contactName().trim()
                                : organization.getName()));
                user.setEmail(request.adminEmail() != null && !request.adminEmail().isBlank()
                        ? request.adminEmail().trim()
                        : request.contactEmail());
                user.setPhone(request.adminPhone() != null && !request.adminPhone().isBlank()
                        ? request.adminPhone().trim()
                        : request.contactPhone());
                user.setOrganizationId(organization.getId());
                user.setDealerId(null);
                user.setStatus(Status.ACTIVE);
                user.setRoles(roles);
                User savedUser = userRepository.save(user);
                adminUserId = savedUser.getId();
                createdAdminUsername = savedUser.getUsername();
            }
        }

        return mapper.toResponse(organization, adminUserId, createdAdminUsername, dealerId);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrganizationResponse> list(String search, Status status, int page, int size, String sort) {
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "id,asc");
        String safeSearch = search == null ? "" : search;
        return PageResponse.of(repository.search(safeSearch, status, pageable).map(mapper::toResponse));
    }

    @Transactional(readOnly = true)
    public OrganizationResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    @Transactional
    public OrganizationResponse update(Long id, OrganizationUpdateRequest request) {
        Organization organization = find(id);
        if (repository.existsByCodeAndIdNot(request.code(), id)) {
            throw new BusinessException("Organization code already exists");
        }
        mapper.update(organization, request);
        return mapper.toResponse(organization);
    }

    @Transactional
    public void delete(Long id) {
        Organization organization = find(id);
        organization.setStatus(Status.INACTIVE);
    }

    private Organization find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
    }
}
