package com.poultrysaas.scoping;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.user.entity.User;
import org.junit.jupiter.api.Test;

class UserScopingTest extends AbstractIntegrationTest {

    @Test
    void dealerCanOnlyAccessTheirOwnDealerRecord() throws Exception {
        Organization org = fixtures.organization("Scoping Alpha");
        Dealer dealer = fixtures.dealer(org.getId(), "Dealer One");
        Dealer otherDealer = fixtures.dealer(org.getId(), "Dealer Two");
        User dealerUser = fixtures.dealerUser(org.getId(), dealer.getId(), "Scope Dealer A");

        String token = loginToken(dealerUser.getUsername(), fixtures.password());

        getAuthed(token, "/test-scope/dealer/" + dealer.getId())
                .andExpect(status().isOk());

        getAuthed(token, "/test-scope/dealer/" + otherDealer.getId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void dealerCanAccessOnlyTheirOwnFarmers() throws Exception {
        Organization org = fixtures.organization("Scoping Beta");
        Dealer dealer = fixtures.dealer(org.getId(), "Dealer Three");
        Dealer otherDealer = fixtures.dealer(org.getId(), "Dealer Four");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "Farmer One");
        Farmer otherFarmer = fixtures.farmer(org.getId(), otherDealer.getId(), "Farmer Two");
        User dealerUser = fixtures.dealerUser(org.getId(), dealer.getId(), "Scope Dealer B");

        String token = loginToken(dealerUser.getUsername(), fixtures.password());

        getAuthed(token, "/test-scope/farmer/" + farmer.getId())
                .andExpect(status().isOk());

        getAuthed(token, "/test-scope/farmer/" + otherFarmer.getId())
                .andExpect(status().isForbidden());
    }

    @Test
    void farmerCanOnlyAccessTheirOwnFarmerRecord() throws Exception {
        Organization org = fixtures.organization("Scoping Gamma");
        Dealer dealer = fixtures.dealer(org.getId(), "Dealer Five");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "Farmer Three");
        Farmer otherFarmer = fixtures.farmer(org.getId(), dealer.getId(), "Farmer Four");
        User farmerUser = fixtures.farmerUser(org.getId(), farmer.getId(), "Scope Farmer A");

        String token = loginToken(farmerUser.getUsername(), fixtures.password());

        getAuthed(token, "/test-scope/farmer/" + farmer.getId())
                .andExpect(status().isOk());

        getAuthed(token, "/test-scope/farmer/" + otherFarmer.getId())
                .andExpect(status().isForbidden());
    }

    @Test
    void dealerCannotAccessDealerFromAnotherOrganization() throws Exception {
        Organization orgA = fixtures.organization("Scoping Delta");
        Organization orgB = fixtures.organization("Scoping Epsilon");
        Dealer dealerA = fixtures.dealer(orgA.getId(), "Dealer Six");
        Dealer dealerB = fixtures.dealer(orgB.getId(), "Dealer Seven");
        User dealerUser = fixtures.dealerUser(orgA.getId(), dealerA.getId(), "Scope Dealer C");

        String token = loginToken(dealerUser.getUsername(), fixtures.password());

        getAuthed(token, "/test-scope/dealer/" + dealerB.getId())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
