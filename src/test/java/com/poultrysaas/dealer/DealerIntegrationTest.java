package com.poultrysaas.dealer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.dealer.dto.DealerCreateRequest;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.dealer.repository.DealerRepository;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.user.entity.User;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class DealerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private DealerRepository dealerRepository;

    private DealerCreateRequest request(String name, String nid) {
        String username = "dealer_" + UUID.randomUUID().toString().substring(0, 8);
        return new DealerCreateRequest(name, username, "Password@123", "dealer@test.com", "01710000001", "Test Address", nid, "Shop One",
                new BigDecimal("50000.00"));
    }

    private ResultActions createDealer(String token, Object body) throws Exception {
        return performAuthed(post("/api/v1/dealers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token);
    }

    @Test
    void createDealerAsOrgAdmin() throws Exception {
        Organization org = fixtures.organization("Dealer Alpha");
        User admin = fixtures.user(org.getId(), "Dealer Admin A", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        createDealer(token, request("Alpha Poultry", "NID-A1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Alpha Poultry"))
                .andExpect(jsonPath("$.data.organizationId").value(org.getId()))
                .andExpect(jsonPath("$.data.creditLimit").value(50000.00))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }

    @Test
    void createDealerAsManager() throws Exception {
        Organization org = fixtures.organization("Dealer Beta");
        User manager = fixtures.user(org.getId(), "Dealer Manager B", "MANAGER");
        String token = loginToken(manager.getUsername(), fixtures.password());

        createDealer(token, request("Beta Poultry", "NID-B1"))
                .andExpect(status().isOk());
    }

    @Test
    void createDealerWithNegativeCreditLimitReturns400() throws Exception {
        Organization org = fixtures.organization("Dealer Gamma");
        User admin = fixtures.user(org.getId(), "Dealer Admin C", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        createDealer(token, new DealerCreateRequest("Gamma Poultry", "dealer_gamma", "Password@123", "gamma@test.com", "01710000001", "Addr", "NID-C1",
                "Shop", new BigDecimal("-1.00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void createDealerWithBlankNameReturns400() throws Exception {
        Organization org = fixtures.organization("Dealer Delta");
        User admin = fixtures.user(org.getId(), "Dealer Admin D", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        createDealer(token, new DealerCreateRequest("  ", "dealer_delta", "Password@123", "delta@test.com", "01710000001", "Addr", "NID-D1",
                "Shop", BigDecimal.ZERO))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createDealerIgnoresBodyOrganizationId() throws Exception {
        Organization orgA = fixtures.organization("Dealer Epsilon");
        Organization orgB = fixtures.organization("Dealer Zeta");
        User adminA = fixtures.user(orgA.getId(), "Dealer Admin E", "ORGANIZATION_ADMIN");
        String token = loginToken(adminA.getUsername(), fixtures.password());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("organizationId", orgB.getId());
        body.put("name", "Epsilon Poultry");
        body.put("username", "dealer_eps_" + UUID.randomUUID().toString().substring(0, 8));
        body.put("password", "Password@123");
        body.put("email", "eps@test.com");
        body.put("phone", "01710000001");
        body.put("address", "Addr");
        body.put("nid", "NID-E1");
        body.put("shopName", "Shop");
        body.put("creditLimit", "1000.00");

        createDealer(token, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.organizationId").value(orgA.getId()));
    }

    @Test
    void createDealerWithDuplicateNidReturns400() throws Exception {
        Organization org = fixtures.organization("Dealer Eta");
        User admin = fixtures.user(org.getId(), "Dealer Admin F", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        createDealer(token, request("Eta One", "DUPLICATE-NID"))
                .andExpect(status().isOk());
        createDealer(token, request("Eta Two", "DUPLICATE-NID"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
    }

    @Test
    void roleRestrictionsForCreate() throws Exception {
        Organization org = fixtures.organization("Dealer Theta");
        User accountant = fixtures.user(org.getId(), "Dealer Accountant G", "ACCOUNTANT");
        User superAdmin = fixtures.superAdmin("Dealer Super G");
        Dealer dealer = fixtures.dealer(org.getId(), "Scope Dealer G");
        User dealerUser = fixtures.dealerUser(org.getId(), dealer.getId(), "Dealer Scope G");

        performAuthed(post("/api/v1/dealers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request("Theta Poultry", "NID-G1"))),
                loginToken(accountant.getUsername(), fixtures.password()))
                .andExpect(status().isForbidden());

        performAuthed(post("/api/v1/dealers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request("Theta Poultry", "NID-G2"))),
                loginToken(dealerUser.getUsername(), fixtures.password()))
                .andExpect(status().isForbidden());

        performAuthed(post("/api/v1/dealers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request("Theta Poultry", "NID-G3"))),
                loginToken(superAdmin.getUsername(), fixtures.password()))
                .andExpect(status().isForbidden());
    }

    @Test
    void listDealersSupportsPaginationSearchAndStatusFilter() throws Exception {
        Organization org = fixtures.organization("Dealer Iota");
        User admin = fixtures.user(org.getId(), "Dealer Admin H", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        createDealer(token, request("Iota Chicken One", "NID-I1")).andExpect(status().isOk());
        createDealer(token, request("Iota Chicken Two", "NID-I2")).andExpect(status().isOk());
        createDealer(token, request("Kappa Duck", "NID-K1")).andExpect(status().isOk());

        getAuthed(token, "/api/v1/dealers?search=Chicken&page=0&size=10")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.content[*].name")
                        .value(containsInAnyOrder("Iota Chicken One", "Iota Chicken Two")));

        String idOfFirst = getAuthed(token, "/api/v1/dealers?search=Kappa&page=0&size=10")
                .andReturn().getResponse().getContentAsString();
        long kappaId = objectMapper.readTree(idOfFirst).path("data").path("content").get(0).path("id").asLong();

        performAuthed(delete("/api/v1/dealers/" + kappaId), token)
                .andExpect(status().isOk());

        getAuthed(token, "/api/v1/dealers?status=INACTIVE&page=0&size=10")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(kappaId));
    }

    @Test
    void getDealerByIdAndCrossOrganizationIsolation() throws Exception {
        Organization orgA = fixtures.organization("Dealer Kappa");
        Organization orgB = fixtures.organization("Dealer Lambda");
        User adminA = fixtures.user(orgA.getId(), "Dealer Admin I", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "Dealer Admin J", "ORGANIZATION_ADMIN");
        Dealer dealerA = fixtures.dealer(orgA.getId(), "Kappa Dealer");

        String tokenA = loginToken(adminA.getUsername(), fixtures.password());
        String tokenB = loginToken(adminB.getUsername(), fixtures.password());

        getAuthed(tokenA, "/api/v1/dealers/" + dealerA.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(dealerA.getId()));

        getAuthed(tokenB, "/api/v1/dealers/" + dealerA.getId())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void updateAndCrossOrganizationUpdateIsolation() throws Exception {
        Organization orgA = fixtures.organization("Dealer Mu");
        Organization orgB = fixtures.organization("Dealer Nu");
        User adminA = fixtures.user(orgA.getId(), "Dealer Admin K", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "Dealer Admin L", "ORGANIZATION_ADMIN");
        Dealer dealerA = fixtures.dealer(orgA.getId(), "Mu Dealer");

        String tokenA = loginToken(adminA.getUsername(), fixtures.password());
        String tokenB = loginToken(adminB.getUsername(), fixtures.password());

        Map<String, Object> updateBody = new LinkedHashMap<>();
        updateBody.put("name", "Mu Dealer Updated");
        updateBody.put("phone", null);
        updateBody.put("address", null);
        updateBody.put("nid", null);
        updateBody.put("shopName", null);
        updateBody.put("creditLimit", "75000.00");
        updateBody.put("status", "ACTIVE");

        performAuthed(put("/api/v1/dealers/" + dealerA.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateBody)), tokenA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Mu Dealer Updated"))
                .andExpect(jsonPath("$.data.creditLimit").value(75000.00));

        performAuthed(put("/api/v1/dealers/" + dealerA.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateBody)), tokenB)
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteDealerIsSoftDelete() throws Exception {
        Organization org = fixtures.organization("Dealer Xi");
        User admin = fixtures.user(org.getId(), "Dealer Admin M", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        String response = createDealer(token, request("Xi Dealer", "NID-X1"))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(response).path("data").path("id").asLong();

        performAuthed(delete("/api/v1/dealers/" + id), token)
                .andExpect(status().isOk());

        Dealer persisted = dealerRepository.findById(id).orElseThrow();
        assertThat(persisted.getStatus().name()).isEqualTo("INACTIVE");
    }

    @Test
    void dealerScopedUserCanOnlySeeAndAccessOwnDealer() throws Exception {
        Organization org = fixtures.organization("Dealer Omicron");
        Dealer own = fixtures.dealer(org.getId(), "Own Dealer");
        Dealer other = fixtures.dealer(org.getId(), "Other Dealer");
        User dealerUser = fixtures.dealerUser(org.getId(), own.getId(), "Dealer Scope O");
        String token = loginToken(dealerUser.getUsername(), fixtures.password());

        getAuthed(token, "/api/v1/dealers?page=0&size=20")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(own.getId()));

        getAuthed(token, "/api/v1/dealers/" + own.getId())
                .andExpect(status().isOk());

        getAuthed(token, "/api/v1/dealers/" + other.getId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void superAdminCannotAccessDealerEndpoints() throws Exception {
        User superAdmin = fixtures.superAdmin("Dealer Super P");
        String token = loginToken(superAdmin.getUsername(), fixtures.password());

        getAuthed(token, "/api/v1/dealers")
                .andExpect(status().isForbidden());
    }
}
