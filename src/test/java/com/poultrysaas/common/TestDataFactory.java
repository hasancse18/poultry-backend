package com.poultrysaas.common;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.dealer.repository.DealerRepository;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.farmer.repository.FarmerRepository;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.organization.entity.OrganizationType;
import com.poultrysaas.organization.repository.OrganizationRepository;
import com.poultrysaas.product.entity.Product;
import com.poultrysaas.product.repository.ProductRepository;
import com.poultrysaas.productcategory.entity.ProductCategory;
import com.poultrysaas.productcategory.repository.ProductCategoryRepository;
import com.poultrysaas.user.entity.Role;
import com.poultrysaas.user.entity.User;
import com.poultrysaas.user.repository.RoleRepository;
import com.poultrysaas.user.repository.UserRepository;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class TestDataFactory {

    private static final String TEST_PASSWORD = "Test@12345";

    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DealerRepository dealerRepository;
    private final FarmerRepository farmerRepository;
    private final ProductCategoryRepository productCategoryRepository;
    private final ProductRepository productRepository;
    private final PasswordEncoder passwordEncoder;

    public TestDataFactory(OrganizationRepository organizationRepository, UserRepository userRepository,
                           RoleRepository roleRepository, DealerRepository dealerRepository,
                           FarmerRepository farmerRepository, ProductCategoryRepository productCategoryRepository,
                           ProductRepository productRepository, PasswordEncoder passwordEncoder) {
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.dealerRepository = dealerRepository;
        this.farmerRepository = farmerRepository;
        this.productCategoryRepository = productCategoryRepository;
        this.productRepository = productRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Organization organization(String label) {
        return organization(label, OrganizationType.POULTRY_COMPANY);
    }

    public Organization organization(String label, OrganizationType type) {
        Organization organization = new Organization();
        organization.setName(label);
        organization.setCode(slug(label) + "_" + suffix());
        organization.setType(type);
        organization.setStatus(Status.ACTIVE);
        return organizationRepository.save(organization);
    }

    public Dealer dealer(Long organizationId, String label) {
        Dealer dealer = new Dealer();
        dealer.setOrganizationId(organizationId);
        dealer.setName(label);
        dealer.setShopName(label + " Shop");
        dealer.setCreditLimit(new BigDecimal("100000.00"));
        dealer.setStatus(Status.ACTIVE);
        return dealerRepository.save(dealer);
    }

    public Farmer farmer(Long organizationId, Long dealerId, String label) {
        Farmer farmer = new Farmer();
        farmer.setOrganizationId(organizationId);
        farmer.setDealerId(dealerId);
        farmer.setName(label);
        farmer.setVillage("Test Village");
        farmer.setStatus(Status.ACTIVE);
        return farmerRepository.save(farmer);
    }

    public ProductCategory category(Long organizationId, String label, String code) {
        ProductCategory category = new ProductCategory();
        category.setOrganizationId(organizationId);
        category.setName(label);
        category.setCode(code);
        category.setStatus(Status.ACTIVE);
        return productCategoryRepository.save(category);
    }

    public Product product(Long organizationId, Long categoryId, String label, String sku) {
        Product product = new Product();
        product.setOrganizationId(organizationId);
        product.setCategoryId(categoryId);
        product.setName(label);
        product.setSku(sku);
        product.setUnit("BAG");
        product.setPurchasePrice(new BigDecimal("100.00"));
        product.setSellingPrice(new BigDecimal("150.00"));
        product.setStatus(Status.ACTIVE);
        return productRepository.save(product);
    }

    public User user(Long organizationId, String label, String... roles) {
        return user(organizationId, label, TEST_PASSWORD, null, null, roles);
    }

    public User dealerUser(Long organizationId, Long dealerId, String label) {
        return user(organizationId, label, TEST_PASSWORD, dealerId, null, "DEALER");
    }

    public User farmerUser(Long organizationId, Long farmerId, String label) {
        return user(organizationId, label, TEST_PASSWORD, null, farmerId, "FARMER");
    }

    public User superAdmin(String label) {
        Long noOrg = null;
        Long noDealer = null;
        Long noFarmer = null;
        return user(noOrg, label, TEST_PASSWORD, noDealer, noFarmer, "SUPER_ADMIN");
    }

    public User user(Long organizationId, String label, String password, Long dealerId, Long farmerId,
                     String... roles) {
        User user = new User();
        user.setUsername(slug(label) + "_" + suffix());
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setFullName(label);
        user.setOrganizationId(organizationId);
        user.setDealerId(dealerId);
        user.setFarmerId(farmerId);
        user.setStatus(Status.ACTIVE);
        Set<Role> roleSet = Arrays.stream(roles)
                .map(roleRepository::findByName)
                .map(role -> role.orElseThrow(() -> new IllegalStateException("Role not found: " + role)))
                .collect(Collectors.toSet());
        user.setRoles(roleSet);
        return userRepository.save(user);
    }

    public User findByUsername(String username) {
        return userRepository.findByUsername(username).orElseThrow();
    }

    public String password() {
        return TEST_PASSWORD;
    }

    private String slug(String label) {
        return label.toLowerCase().replaceAll("[^a-z0-9]", "_");
    }

    private String suffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}
