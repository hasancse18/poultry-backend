package com.poultrysaas.farmer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.farmer.dto.FarmerCreateRequest;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.farmer.repository.FarmerRepository;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.user.entity.User;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class FarmerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private FarmerRepository farmerRepository;

    private FarmerCreateRequest request(Long dealerId, String name, String nid) {
        String username = "farmer_" + UUID.randomUUID().toString().substring(0, 8);
        return new FarmerCreateRequest(dealerId, name, username, "Password@123", "farmer@test.com", "01720000001", "Farm Address", "Village One", nid);
    }

    private ResultActions createFarmer(String token, Object body) throws Exception {
        return performAuthed(post("/api/v1/farmers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token);
    }

    @Test
    void createFarmerWithSameOrgDealer() throws Exception {
        Organization org = fixtures.organization("Farmer Alpha");
        Dealer dealer = fixtures.dealer(org.getId(), "Alpha Dealer");
        User admin = fixtures.user(org.getId(), "Farmer Admin A", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        createFarmer(token, request(dealer.getId(), "Alpha Farmer", "FNID-A1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dealerId").value(dealer.getId()))
                .andExpect(jsonPath("$.data.organizationId").value(org.getId()))
                .andExpect(jsonPath("$.data.village").value("Village One"));
    }

    @Test
    void createFarmerWithCrossOrgDealerReturns400() throws Exception {
        Organization orgA = fixtures.organization("Farmer Beta");
        Organization orgB = fixtures.organization("Farmer Gamma");
        Dealer dealerB = fixtures.dealer(orgB.getId(), "Foreign Dealer");
        User adminA = fixtures.user(orgA.getId(), "Farmer Admin B", "ORGANIZATION_ADMIN");
        String token = loginToken(adminA.getUsername(), fixtures.password());

        createFarmer(token, request(dealerB.getId(), "Beta Farmer", "FNID-B1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
    }

    @Test
    void createFarmerWithNonexistentDealerReturns400() throws Exception {
        Organization org = fixtures.organization("Farmer Delta");
        User admin = fixtures.user(org.getId(), "Farmer Admin C", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        createFarmer(token, request(999999L, "Delta Farmer", "FNID-D1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createFarmerByManagerAndAccountant() throws Exception {
        Organization org = fixtures.organization("Farmer Epsilon");
        Dealer dealer = fixtures.dealer(org.getId(), "Epsilon Dealer");
        User manager = fixtures.user(org.getId(), "Farmer Manager D", "MANAGER");
        User accountant = fixtures.user(org.getId(), "Farmer Accountant D", "ACCOUNTANT");

        createFarmer(loginToken(manager.getUsername(), fixtures.password()),
                request(dealer.getId(), "Epsilon Farmer", "FNID-E1"))
                .andExpect(status().isOk());

        createFarmer(loginToken(accountant.getUsername(), fixtures.password()),
                request(dealer.getId(), "Epsilon Farmer Two", "FNID-E2"))
                .andExpect(status().isForbidden());
    }

    @Test
    void listFarmersSupportsDealerFilterAndSearch() throws Exception {
        Organization org = fixtures.organization("Farmer Zeta");
        Dealer dealerOne = fixtures.dealer(org.getId(), "Zeta One");
        Dealer dealerTwo = fixtures.dealer(org.getId(), "Zeta Two");
        User admin = fixtures.user(org.getId(), "Farmer Admin E", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        createFarmer(token, request(dealerOne.getId(), "Zeta Farmer One", "FNID-Z1"))
                .andExpect(status().isOk());
        createFarmer(token, request(dealerOne.getId(), "Zeta Farmer Two", "FNID-Z2"))
                .andExpect(status().isOk());
        createFarmer(token, request(dealerTwo.getId(), "Zeta Farmer Three", "FNID-Z3"))
                .andExpect(status().isOk());

        getAuthed(token, "/api/v1/farmers?dealerId=" + dealerOne.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2));

        getAuthed(token, "/api/v1/farmers?dealerId=" + dealerOne.getId() + "&search=Farmer One")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].name").value("Zeta Farmer One"));
    }

    @Test
    void getFarmerCrossOrganizationIsolation() throws Exception {
        Organization orgA = fixtures.organization("Farmer Eta");
        Organization orgB = fixtures.organization("Farmer Theta");
        Dealer dealerA = fixtures.dealer(orgA.getId(), "Eta Dealer");
        Farmer farmerA = fixtures.farmer(orgA.getId(), dealerA.getId(), "Eta Farmer");
        User adminA = fixtures.user(orgA.getId(), "Farmer Admin F", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "Farmer Admin G", "ORGANIZATION_ADMIN");

        getAuthed(loginToken(adminA.getUsername(), fixtures.password()), "/api/v1/farmers/" + farmerA.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(farmerA.getId()));

        getAuthed(loginToken(adminB.getUsername(), fixtures.password()), "/api/v1/farmers/" + farmerA.getId())
                .andExpect(status().isNotFound());
    }

    @Test
    void updateFarmerCannotReassignToCrossOrgDealer() throws Exception {
        Organization orgA = fixtures.organization("Farmer Iota");
        Organization orgB = fixtures.organization("Farmer Kappa");
        Dealer dealerA = fixtures.dealer(orgA.getId(), "Iota Dealer");
        Dealer dealerB = fixtures.dealer(orgB.getId(), "Kappa Dealer");
        Farmer farmerA = fixtures.farmer(orgA.getId(), dealerA.getId(), "Iota Farmer");
        User adminA = fixtures.user(orgA.getId(), "Farmer Admin H", "ORGANIZATION_ADMIN");
        String token = loginToken(adminA.getUsername(), fixtures.password());

        java.util.Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("dealerId", dealerB.getId());
        body.put("name", "Iota Farmer Updated");
        body.put("phone", null);
        body.put("address", null);
        body.put("village", null);
        body.put("nid", null);
        body.put("status", "ACTIVE");

        performAuthed(put("/api/v1/farmers/" + farmerA.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteFarmerIsSoftDelete() throws Exception {
        Organization org = fixtures.organization("Farmer Lambda");
        Dealer dealer = fixtures.dealer(org.getId(), "Lambda Dealer");
        User admin = fixtures.user(org.getId(), "Farmer Admin I", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        String response = createFarmer(token, request(dealer.getId(), "Lambda Farmer", "FNID-L1"))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(response).path("data").path("id").asLong();

        performAuthed(delete("/api/v1/farmers/" + id), token)
                .andExpect(status().isOk());

        Farmer persisted = farmerRepository.findById(id).orElseThrow();
        assertThat(persisted.getStatus().name()).isEqualTo("INACTIVE");
    }

    @Test
    void dealerScopedUserOnlySeesAndManagesOwnDealerFarmers() throws Exception {
        Organization org = fixtures.organization("Farmer Mu");
        Dealer own = fixtures.dealer(org.getId(), "Own Dealer");
        Dealer other = fixtures.dealer(org.getId(), "Other Dealer");
        Farmer ownFarmer = fixtures.farmer(org.getId(), own.getId(), "Own Farmer");
        Farmer otherFarmer = fixtures.farmer(org.getId(), other.getId(), "Other Farmer");
        User dealerUser = fixtures.dealerUser(org.getId(), own.getId(), "Farmer Scope Mu");
        String token = loginToken(dealerUser.getUsername(), fixtures.password());

        getAuthed(token, "/api/v1/farmers?dealerId=" + other.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(ownFarmer.getId()));

        getAuthed(token, "/api/v1/farmers/" + ownFarmer.getId())
                .andExpect(status().isOk());

        getAuthed(token, "/api/v1/farmers/" + otherFarmer.getId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void farmerScopedUserOnlyAccessesOwnFarmer() throws Exception {
        Organization org = fixtures.organization("Farmer Nu");
        Dealer dealer = fixtures.dealer(org.getId(), "Nu Dealer");
        Farmer ownFarmer = fixtures.farmer(org.getId(), dealer.getId(), "Own Farmer Nu");
        Farmer otherFarmer = fixtures.farmer(org.getId(), dealer.getId(), "Other Farmer Nu");
        User farmerUser = fixtures.farmerUser(org.getId(), ownFarmer.getId(), "Farmer Scope Nu");
        String token = loginToken(farmerUser.getUsername(), fixtures.password());

        getAuthed(token, "/api/v1/farmers?page=0&size=20")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(ownFarmer.getId()));

        getAuthed(token, "/api/v1/farmers/" + ownFarmer.getId())
                .andExpect(status().isOk());

        getAuthed(token, "/api/v1/farmers/" + otherFarmer.getId())
                .andExpect(status().isForbidden());
    }
}
