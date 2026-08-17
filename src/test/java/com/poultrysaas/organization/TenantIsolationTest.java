package com.poultrysaas.organization;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.user.entity.User;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class TenantIsolationTest extends AbstractIntegrationTest {

    @Test
    void organizationUserCanOnlySeeTheirOwnOrganizationUsers() throws Exception {
        Organization orgA = fixtures.organization("Tenant Alpha");
        Organization orgB = fixtures.organization("Tenant Beta");
        User adminA = fixtures.user(orgA.getId(), "Isolation Admin A", "ORGANIZATION_ADMIN");
        User otherA = fixtures.user(orgA.getId(), "Isolation Other A", "MANAGER");
        User adminB = fixtures.user(orgB.getId(), "Isolation Admin B", "ORGANIZATION_ADMIN");

        String token = loginToken(adminA.getUsername(), fixtures.password());

        getAuthed(token, "/api/v1/users?page=0&size=20")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.content[*].username")
                        .value(containsInAnyOrder(adminA.getUsername(), otherA.getUsername())));
    }

    @Test
    void organizationUserCannotReadAnotherOrganizationsUser() throws Exception {
        Organization orgA = fixtures.organization("Tenant Gamma");
        Organization orgB = fixtures.organization("Tenant Delta");
        User adminA = fixtures.user(orgA.getId(), "Isolation Admin C", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "Isolation Admin D", "ORGANIZATION_ADMIN");

        String token = loginToken(adminA.getUsername(), fixtures.password());

        getAuthed(token, "/api/v1/users/" + adminB.getId())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void organizationUserCannotUpdateAnotherOrganizationsUser() throws Exception {
        Organization orgA = fixtures.organization("Tenant Epsilon");
        Organization orgB = fixtures.organization("Tenant Zeta");
        User adminA = fixtures.user(orgA.getId(), "Isolation Admin E", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "Isolation Admin F", "ORGANIZATION_ADMIN");

        String token = loginToken(adminA.getUsername(), fixtures.password());
        java.util.Map<String, Object> updateBody = new java.util.LinkedHashMap<>();
        updateBody.put("fullName", "Hacked Name");
        updateBody.put("email", null);
        updateBody.put("phone", null);
        updateBody.put("roles", java.util.Set.of("MANAGER"));
        updateBody.put("status", "ACTIVE");
        String body = objectMapper.writeValueAsString(updateBody);

        performAuthed(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/api/v1/users/" + adminB.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body), token)
                .andExpect(status().isNotFound());
    }

    @Test
    void organizationUserCannotCreateOrganizations() throws Exception {
        Organization orgA = fixtures.organization("Tenant Eta");
        User adminA = fixtures.user(orgA.getId(), "Isolation Admin G", "ORGANIZATION_ADMIN");

        String token = loginToken(adminA.getUsername(), fixtures.password());
        java.util.Map<String, Object> orgBody = new java.util.LinkedHashMap<>();
        orgBody.put("name", "Rogue Org");
        orgBody.put("code", "ROGUE01");
        orgBody.put("contactName", null);
        orgBody.put("contactEmail", null);
        orgBody.put("contactPhone", null);
        orgBody.put("address", null);
        String body = objectMapper.writeValueAsString(orgBody);

        performAuthed(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/v1/organizations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body), token)
                .andExpect(status().isForbidden());
    }

    @Test
    void superAdminCanAccessAllOrganizations() throws Exception {
        Organization orgA = fixtures.organization("Tenant Theta");
        Organization orgB = fixtures.organization("Tenant Iota");
        User superAdmin = fixtures.superAdmin("Isolation Super Admin");

        String token = loginToken(superAdmin.getUsername(), fixtures.password());

        getAuthed(token, "/api/v1/organizations?page=0&size=50")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.content[*].code")
                        .value(containsInAnyOrder(orgA.getCode(), orgB.getCode())));

        getAuthed(token, "/api/v1/organizations/" + orgB.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(orgB.getId()));
    }

    @Test
    void orgBAdminCannotSeeOrgAUser() throws Exception {
        Organization orgA = fixtures.organization("Tenant Kappa");
        Organization orgB = fixtures.organization("Tenant Lambda");
        User adminA = fixtures.user(orgA.getId(), "Isolation Admin H", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "Isolation Admin I", "ORGANIZATION_ADMIN");

        String token = loginToken(adminB.getUsername(), fixtures.password());

        getAuthed(token, "/api/v1/users/" + adminA.getId())
                .andExpect(status().isNotFound());
    }
}
