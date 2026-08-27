package com.poultrysaas.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.dealer.repository.DealerRepository;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.organization.entity.OrganizationType;
import com.poultrysaas.product.entity.Product;
import com.poultrysaas.product.repository.ProductRepository;
import com.poultrysaas.productcategory.entity.ProductCategory;
import com.poultrysaas.user.entity.User;
import com.poultrysaas.user.repository.UserRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class OrganizationTypeTest extends AbstractIntegrationTest {

    @Autowired
    private DealerRepository dealerRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    private long createOrg(String token, String name, String code, String type) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("code", code);
        body.put("contactName", null);
        body.put("contactEmail", null);
        body.put("contactPhone", null);
        body.put("address", null);
        if (type != null) {
            body.put("type", type);
        }
        String response = performAuthed(post("/api/v1/organizations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private void createDealer(String token, String name, String nid) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("username", "d_" + UUID.randomUUID().toString().substring(0, 8));
        body.put("password", "Password@123");
        body.put("nid", nid);
        body.put("creditLimit", "100000.00");
        performAuthed(post("/api/v1/dealers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk());
    }

    private long createFarmer(String token, long dealerId, String name) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", dealerId);
        body.put("name", name);
        body.put("username", "f_" + UUID.randomUUID().toString().substring(0, 8));
        body.put("password", "Password@123");
        String response = performAuthed(post("/api/v1/farmers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private void purchase(String token, long productId, String quantity) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("productId", productId);
        body.put("quantity", quantity);
        performAuthed(post("/api/v1/inventory/purchase")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk());
    }

    @Test
    void companyModeSupportsMultipleDealersAndFarmers() throws Exception {
        User superAdmin = fixtures.superAdmin("OrgType Super A");
        String superToken = loginToken(superAdmin.getUsername(), fixtures.password());
        long orgId = createOrg(superToken, "ABC Poultry Ltd.", "ABC-POU", "POULTRY_COMPANY");
        User admin = fixtures.user(orgId, "OrgType Admin A", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        createDealer(token, "Dealer Rahim", "NID-RAHIM");
        createDealer(token, "Dealer Karim", "NID-KARIM");
        Dealer rahim = dealerRepository.findAll().stream()
                .filter(d -> d.getOrganizationId().equals(orgId) && d.getName().equals("Dealer Rahim"))
                .findFirst().orElseThrow();
        Dealer karim = dealerRepository.findAll().stream()
                .filter(d -> d.getOrganizationId().equals(orgId) && d.getName().equals("Dealer Karim"))
                .findFirst().orElseThrow();

        long farmerA = createFarmer(token, rahim.getId(), "Farmer A");
        long farmerB = createFarmer(token, rahim.getId(), "Farmer B");
        long farmerC = createFarmer(token, karim.getId(), "Farmer C");

        getAuthed(token, "/api/v1/dealers")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2));
        getAuthed(token, "/api/v1/farmers")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3));

        getAuthed(superToken, "/api/v1/organizations/" + orgId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type").value("POULTRY_COMPANY"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }

    @Test
    void companyModeDealerUserIsScopedAndCannotWrite() throws Exception {
        Organization org = fixtures.organization("Company Mode Scope");
        Dealer own = fixtures.dealer(org.getId(), "Own Dealer");
        Dealer other = fixtures.dealer(org.getId(), "Other Dealer");
        fixtures.farmer(org.getId(), own.getId(), "Own Farmer");
        fixtures.farmer(org.getId(), other.getId(), "Other Farmer");
        User dealerUser = fixtures.dealerUser(org.getId(), own.getId(), "Company Scope Dealer");
        String token = loginToken(dealerUser.getUsername(), fixtures.password());

        getAuthed(token, "/api/v1/dealers")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
        getAuthed(token, "/api/v1/farmers")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", own.getId());
        body.put("name", "Rogue Farmer");
        body.put("username", "rogue_f_" + UUID.randomUUID().toString().substring(0, 8));
        body.put("password", "Password@123");
        performAuthed(post("/api/v1/farmers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isForbidden());
    }

    @Test
    void independentDealerOrgOperatesWithoutParentCompany() throws Exception {
        User superAdmin = fixtures.superAdmin("OrgType Super B");
        String superToken = loginToken(superAdmin.getUsername(), fixtures.password());
        long orgId = createOrg(superToken, "Rahim Traders", "RAHIM-TR", "DEALER");
        User admin = fixtures.user(orgId, "Rahim Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        getAuthed(superToken, "/api/v1/organizations/" + orgId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type").value("DEALER"));

        createDealer(token, "Rahim Profile", "NID-RAHIM-PROFILE");
        Dealer profile = dealerRepository.findAll().stream()
                .filter(d -> d.getOrganizationId().equals(orgId))
                .findFirst().orElseThrow();

        long farmer = createFarmer(token, profile.getId(), "Farmer A");

        ProductCategory category = fixtures.category(orgId, "Broiler", "BROILER");
        Map<String, Object> productBody = new LinkedHashMap<>();
        productBody.put("categoryId", category.getId());
        productBody.put("name", "Broiler Feed");
        productBody.put("sku", "BR-FEED");
        productBody.put("unit", "BAG");
        productBody.put("purchasePrice", "100.00");
        productBody.put("sellingPrice", "150.00");
        String productResponse = performAuthed(post("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(productBody)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long productId = objectMapper.readTree(productResponse).path("data").path("id").asLong();

        purchase(token, productId, "500.00");

        getAuthed(token, "/api/v1/inventory")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].quantity").value(500.00));
        getAuthed(token, "/api/v1/farmers")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void dealerRoleInDealerOrgManagesOwnBusinessButNotProducts() throws Exception {
        Organization org = fixtures.organization("Independent Mode", OrganizationType.DEALER);
        Dealer profile = fixtures.dealer(org.getId(), "Profile");
        fixtures.farmer(org.getId(), profile.getId(), "Farmer One");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Own Feed", "OWN-FEED");
        User dealerUser = fixtures.dealerUser(org.getId(), profile.getId(), "Ind Dealer User");
        String token = loginToken(dealerUser.getUsername(), fixtures.password());

        Map<String, Object> updateBody = new LinkedHashMap<>();
        updateBody.put("name", "Profile Renamed");
        updateBody.put("phone", null);
        updateBody.put("address", null);
        updateBody.put("nid", null);
        updateBody.put("shopName", "Rahim Traders");
        updateBody.put("creditLimit", "200000.00");
        updateBody.put("status", "ACTIVE");
        performAuthed(put("/api/v1/dealers/" + profile.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateBody)), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Profile Renamed"));

        long farmer = createFarmer(token, profile.getId(), "Farmer Two");
        getAuthed(token, "/api/v1/farmers")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2));

        purchase(token, product.getId(), "300.00");

        getAuthed(token, "/api/v1/inventory")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        Map<String, Object> productBody = new LinkedHashMap<>();
        productBody.put("categoryId", category.getId());
        productBody.put("name", "Rogue Product");
        productBody.put("sku", "ROGUE-P");
        productBody.put("unit", null);
        productBody.put("purchasePrice", "1.00");
        productBody.put("sellingPrice", "2.00");
        performAuthed(post("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(productBody)), token)
                .andExpect(status().isForbidden());
    }

    @Test
    void dealerOrganizationAllowsOnlyOneDealerProfile() throws Exception {
        Organization org = fixtures.organization("One Profile", OrganizationType.DEALER);
        User admin = fixtures.user(org.getId(), "One Profile Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        createDealer(token, "First Profile", "NID-FIRST");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", "Second Profile");
        body.put("username", "second_dealer_" + UUID.randomUUID().toString().substring(0, 8));
        body.put("password", "Password@123");
        body.put("nid", "NID-SECOND");
        body.put("creditLimit", "50000.00");
        performAuthed(post("/api/v1/dealers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
    }

    @Test
    void organizationTypeValidationDefaultAndImmutability() throws Exception {
        User superAdmin = fixtures.superAdmin("OrgType Super C");
        String superToken = loginToken(superAdmin.getUsername(), fixtures.password());

        long defaultOrg = createOrg(superToken, "Default Type Org", "DEFAULT-ORG", null);
        getAuthed(superToken, "/api/v1/organizations/" + defaultOrg)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type").value("POULTRY_COMPANY"));

        long dealerOrg = createOrg(superToken, "Dealer Type Org", "DEALER-ORG", "DEALER");
        getAuthed(superToken, "/api/v1/organizations/" + dealerOrg)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type").value("DEALER"));

        Map<String, Object> invalid = new LinkedHashMap<>();
        invalid.put("name", "Bad Type Org");
        invalid.put("code", "BAD-TYPE");
        invalid.put("type", "FARM");
        performAuthed(post("/api/v1/organizations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalid)), superToken)
                .andExpect(status().isBadRequest());

        Map<String, Object> updateBody = new LinkedHashMap<>();
        updateBody.put("name", "Renamed Org");
        updateBody.put("code", "DEFAULT-ORG");
        updateBody.put("contactName", null);
        updateBody.put("contactEmail", null);
        updateBody.put("contactPhone", null);
        updateBody.put("address", null);
        performAuthed(put("/api/v1/organizations/" + defaultOrg)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateBody)), superToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type").value("POULTRY_COMPANY"));
    }

    @Test
    void companyModeTenantIsolation() throws Exception {
        Organization orgA = fixtures.organization("Company A");
        Organization orgB = fixtures.organization("Company B");
        User adminB = fixtures.user(orgB.getId(), "Company B Admin", "ORGANIZATION_ADMIN");
        String tokenB = loginToken(adminB.getUsername(), fixtures.password());

        Dealer dealerB = fixtures.dealer(orgB.getId(), "Dealer B");

        Map<String, Object> farmerBody = new LinkedHashMap<>();
        farmerBody.put("dealerId", dealerB.getId());
        farmerBody.put("name", "Cross Tenant Farmer");
        farmerBody.put("username", "cross_f_" + UUID.randomUUID().toString().substring(0, 8));
        farmerBody.put("password", "Password@123");
        performAuthed(post("/api/v1/farmers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(farmerBody)), tokenB)
                .andExpect(status().isOk());

        User adminA = fixtures.user(orgA.getId(), "Company A Admin", "ORGANIZATION_ADMIN");
        String tokenA = loginToken(adminA.getUsername(), fixtures.password());
        performAuthed(post("/api/v1/farmers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(farmerBody)), tokenA)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
    }

    @Test
    void independentDealerTenantIsolation() throws Exception {
        Organization dealerOrg = fixtures.organization("Independent A", OrganizationType.DEALER);
        Organization companyOrg = fixtures.organization("Company B");
        Dealer profile = fixtures.dealer(dealerOrg.getId(), "Ind Profile");
        ProductCategory categoryB = fixtures.category(companyOrg.getId(), "Feed", "FEED");
        Product productB = fixtures.product(companyOrg.getId(), categoryB.getId(), "Company Product", "COMP-PROD");

        User dealerAdmin = fixtures.user(dealerOrg.getId(), "Ind Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(dealerAdmin.getUsername(), fixtures.password());

        Map<String, Object> productBody = new LinkedHashMap<>();
        productBody.put("categoryId", categoryB.getId());
        productBody.put("name", "Cross Product");
        productBody.put("sku", "CROSS-P");
        productBody.put("unit", null);
        productBody.put("purchasePrice", "1.00");
        productBody.put("sellingPrice", "2.00");
        performAuthed(post("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(productBody)), token)
                .andExpect(status().isBadRequest());

        Map<String, Object> purchaseBody = new LinkedHashMap<>();
        purchaseBody.put("productId", productB.getId());
        purchaseBody.put("quantity", "10.00");
        performAuthed(post("/api/v1/inventory/purchase")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(purchaseBody)), token)
                .andExpect(status().isBadRequest());

        getAuthed(token, "/api/v1/dealers/" + profile.getId())
                .andExpect(status().isOk());
        getAuthed(token, "/api/v1/farmers?dealerId=" + profile.getId())
                .andExpect(status().isOk());
        assertThat(dealerRepository.findByOrganizationIdAndId(dealerOrg.getId(), profile.getId()))
                .isPresent();
        assertThat(productRepository.findAll().stream()
                .filter(p -> p.getOrganizationId().equals(dealerOrg.getId())))
                .isEmpty();
    }

    @Test
    void createCompanyOrganizationWithInitialAdmin_SucceedsAndCanLogin() throws Exception {
        User superAdmin = fixtures.superAdmin("OrgType Super UserProvision A");
        String superToken = loginToken(superAdmin.getUsername(), fixtures.password());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", "Sonali Poultry Agro");
        body.put("code", "SONALI-AGRO");
        body.put("type", "POULTRY_COMPANY");
        body.put("contactName", "Sonali Admin");
        body.put("contactEmail", "admin@sonaliagro.com");
        body.put("contactPhone", "01711112233");
        body.put("adminUsername", "sonali_admin");
        body.put("adminPassword", "Password@123");
        body.put("adminFullName", "Sonali Admin User");

        String response = performAuthed(post("/api/v1/organizations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), superToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type").value("POULTRY_COMPANY"))
                .andExpect(jsonPath("$.data.adminUsername").value("sonali_admin"))
                .andReturn().getResponse().getContentAsString();

        long orgId = objectMapper.readTree(response).path("data").path("id").asLong();
        long adminUserId = objectMapper.readTree(response).path("data").path("adminUserId").asLong();

        User createdUser = userRepository.findById(adminUserId).orElseThrow();
        assertThat(createdUser.getOrganizationId()).isEqualTo(orgId);
        assertThat(createdUser.getDealerId()).isNull();
        assertThat(createdUser.getRoles().stream().map(r -> r.getName()).toList())
                .containsExactly("ORGANIZATION_ADMIN");

        String adminToken = loginToken("sonali_admin", "Password@123");
        getAuthed(adminToken, "/api/v1/auth/me")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("sonali_admin"))
                .andExpect(jsonPath("$.data.organizationId").value(orgId));
    }

    @Test
    void createDealerOrganizationWithInitialDealerAndUser_SucceedsAndCanLogin() throws Exception {
        User superAdmin = fixtures.superAdmin("OrgType Super UserProvision B");
        String superToken = loginToken(superAdmin.getUsername(), fixtures.password());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", "Bhai Bhai Feed & Chicks");
        body.put("code", "BHAIBHAI-DLR");
        body.put("type", "DEALER");
        body.put("contactName", "Hasan Dealer");
        body.put("contactEmail", "hasan@bhaibhai.com");
        body.put("contactPhone", "01822223344");
        body.put("adminUsername", "bhaibhai_dealer");
        body.put("adminPassword", "DealerPass@123");
        body.put("dealerPhone", "01822223344");
        body.put("dealerShopName", "Bhai Bhai Enterprise");

        String response = performAuthed(post("/api/v1/organizations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), superToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.type").value("DEALER"))
                .andExpect(jsonPath("$.data.adminUsername").value("bhaibhai_dealer"))
                .andReturn().getResponse().getContentAsString();

        long orgId = objectMapper.readTree(response).path("data").path("id").asLong();
        long adminUserId = objectMapper.readTree(response).path("data").path("adminUserId").asLong();
        long dealerId = objectMapper.readTree(response).path("data").path("dealerId").asLong();

        Dealer createdDealer = dealerRepository.findById(dealerId).orElseThrow();
        assertThat(createdDealer.getOrganizationId()).isEqualTo(orgId);
        assertThat(createdDealer.getName()).isEqualTo("Hasan Dealer");
        assertThat(createdDealer.getPhone()).isEqualTo("01822223344");

        User createdUser = userRepository.findById(adminUserId).orElseThrow();
        assertThat(createdUser.getOrganizationId()).isEqualTo(orgId);
        assertThat(createdUser.getDealerId()).isEqualTo(dealerId);
        assertThat(createdUser.getRoles().stream().map(r -> r.getName()).toList())
                .containsExactlyInAnyOrder("ORGANIZATION_ADMIN", "DEALER");

        String dealerToken = loginToken("bhaibhai_dealer", "DealerPass@123");
        getAuthed(dealerToken, "/api/v1/auth/me")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("bhaibhai_dealer"))
                .andExpect(jsonPath("$.data.organizationId").value(orgId))
                .andExpect(jsonPath("$.data.dealerId").value(dealerId));
    }

    @Test
    void createOrganizationWithDuplicateUsername_ThrowsBusinessError() throws Exception {
        User superAdmin = fixtures.superAdmin("OrgType Super DupCheck");
        String superToken = loginToken(superAdmin.getUsername(), fixtures.password());

        Map<String, Object> body1 = new LinkedHashMap<>();
        body1.put("name", "Existing User Org");
        body1.put("code", "EXIST-ORG");
        body1.put("adminUsername", "duplicate_user");
        body1.put("adminPassword", "Password@123");

        performAuthed(post("/api/v1/organizations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body1)), superToken)
                .andExpect(status().isOk());

        Map<String, Object> body2 = new LinkedHashMap<>();
        body2.put("name", "Second Org With Same Username");
        body2.put("code", "SECOND-ORG");
        body2.put("adminUsername", "duplicate_user");
        body2.put("adminPassword", "Password@456");

        performAuthed(post("/api/v1/organizations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body2)), superToken)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
    }
}
