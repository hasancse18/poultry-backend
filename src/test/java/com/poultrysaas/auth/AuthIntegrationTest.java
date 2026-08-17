package com.poultrysaas.auth;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.common.entity.Status;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.user.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class AuthIntegrationTest extends AbstractIntegrationTest {

    @Test
    void loginSuccessReturnsBearerToken() throws Exception {
        Organization org = fixtures.organization("Alpha Farm");
        User admin = fixtures.user(org.getId(), "Alpha Admin", "ORGANIZATION_ADMIN");

        login(admin.getUsername(), fixtures.password())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.expiresIn").isNumber());
    }

    @Test
    void loginWithUnknownUsernameReturns401() throws Exception {
        login("no-such-user", fixtures.password())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void loginWithWrongPasswordReturns401() throws Exception {
        Organization org = fixtures.organization("Beta Farm");
        User admin = fixtures.user(org.getId(), "Beta Admin", "ORGANIZATION_ADMIN");

        login(admin.getUsername(), "WrongPassword1!")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void loginWithDisabledAccountReturns403() throws Exception {
        Organization org = fixtures.organization("Gamma Farm");
        User admin = fixtures.user(org.getId(), "Gamma Admin", "ORGANIZATION_ADMIN");
        admin.setStatus(Status.INACTIVE);

        login(admin.getUsername(), fixtures.password())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void meEndpointReturnsAuthenticatedUserIdentity() throws Exception {
        Organization org = fixtures.organization("Delta Farm");
        User admin = fixtures.user(org.getId(), "Delta Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        getAuthed(token, "/api/v1/auth/me")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value(admin.getUsername()))
                .andExpect(jsonPath("$.data.organizationId").value(org.getId()))
                .andExpect(jsonPath("$.data.roles").value(containsInAnyOrder("ORGANIZATION_ADMIN")))
                .andExpect(jsonPath("$.data.password").doesNotExist());
    }

    @Test
    void meEndpointRequiresAuthentication() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.token.value"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }
}
