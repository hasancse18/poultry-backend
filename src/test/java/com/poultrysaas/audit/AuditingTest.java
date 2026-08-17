package com.poultrysaas.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.user.entity.User;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

class AuditingTest extends AbstractIntegrationTest {

    @Test
    void createUserRecordsAuthenticatedAuditor() throws Exception {
        Organization org = fixtures.organization("Audit Alpha");
        User admin = fixtures.user(org.getId(), "Audit Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        String username = "audit_new_" + UUID.randomUUID().toString().substring(0, 8);
        String body = objectMapper.writeValueAsString(Map.of(
                "username", username,
                "password", "Create@12345",
                "fullName", "Created User",
                "email", username + "@example.com",
                "phone", "1234567890",
                "roles", Set.of("MANAGER")));

        performAuthed(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value(username))
                .andExpect(jsonPath("$.data.password").doesNotExist());

        User created = fixtures.findByUsername(username);
        assertThat(created.getCreatedBy()).isEqualTo(admin.getUsername());
        assertThat(created.getUpdatedBy()).isEqualTo(admin.getUsername());
        assertThat(created.getCreatedAt()).isNotNull();
    }

    @Test
    void updateUserRecordsUpdaterAsLastModifiedBy() throws Exception {
        Organization org = fixtures.organization("Audit Beta");
        User admin = fixtures.user(org.getId(), "Audit Admin B", "ORGANIZATION_ADMIN");
        User manager = fixtures.user(org.getId(), "Audit Manager B", "MANAGER");
        String token = loginToken(admin.getUsername(), fixtures.password());

        Map<String, Object> updateBody = new java.util.LinkedHashMap<>();
        updateBody.put("fullName", "Updated Name");
        updateBody.put("email", null);
        updateBody.put("phone", null);
        updateBody.put("roles", Set.of("MANAGER", "ACCOUNTANT"));
        updateBody.put("status", "ACTIVE");
        String body = objectMapper.writeValueAsString(updateBody);

        performAuthed(put("/api/v1/users/" + manager.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Updated Name"));

        loginAs(admin);
        User updated = fixtures.findByUsername(manager.getUsername());
        assertThat(updated.getUpdatedBy()).isEqualTo(admin.getUsername());
        assertThat(updated.getFullName()).isEqualTo("Updated Name");
    }

    @Test
    void loginDoesNotExposePasswordHash() throws Exception {
        Organization org = fixtures.organization("Audit Gamma");
        User admin = fixtures.user(org.getId(), "Audit Admin C", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        getAuthed(token, "/api/v1/auth/me")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());

        User persisted = fixtures.findByUsername(admin.getUsername());
        assertThat(persisted.getPasswordHash()).startsWith("$2");
        assertThat(persisted.getPasswordHash()).isNotEqualTo("Test@12345");
    }
}
