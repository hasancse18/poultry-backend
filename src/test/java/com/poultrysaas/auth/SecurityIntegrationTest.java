package com.poultrysaas.auth;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.user.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class SecurityIntegrationTest extends AbstractIntegrationTest {

    @Test
    void unauthenticatedAccessReturns401() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.path").value("/api/v1/users"));
    }

    @Test
    void organizationAdminCannotAccessSuperAdminEndpoints() throws Exception {
        Organization org = fixtures.organization("Epsilon Farm");
        User admin = fixtures.user(org.getId(), "Epsilon Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        getAuthed(token, "/api/v1/organizations")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void managerCannotManageUsers() throws Exception {
        Organization org = fixtures.organization("Zeta Farm");
        User manager = fixtures.user(org.getId(), "Zeta Manager", "MANAGER");
        String token = loginToken(manager.getUsername(), fixtures.password());

        getAuthed(token, "/api/v1/users")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void superAdminCannotManageOrganizationUsers() throws Exception {
        User superAdmin = fixtures.superAdmin("Zeta Super Admin");
        String token = loginToken(superAdmin.getUsername(), fixtures.password());

        getAuthed(token, "/api/v1/users")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void loginEndpointIsPublic() throws Exception {
        Organization org = fixtures.organization("Eta Farm");
        User admin = fixtures.user(org.getId(), "Eta Admin", "ORGANIZATION_ADMIN");

        login(admin.getUsername(), fixtures.password())
                .andExpect(status().isOk());
    }
}
