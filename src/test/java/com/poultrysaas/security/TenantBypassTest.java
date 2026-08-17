package com.poultrysaas.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.user.entity.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;

/**
 * Security verification: attempts to override or bypass the tenant context via
 * request body/path/query must fail, and invalid JWTs must be rejected.
 */
class TenantBypassTest extends AbstractIntegrationTest {

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.jwt.issuer}")
    private String jwtIssuer;

    @Test
    void supplyingForeignOrganizationIdInBodyCannotCreateDataForAnotherOrganization() throws Exception {
        Organization orgA = fixtures.organization("Bypass Alpha");
        Organization orgB = fixtures.organization("Bypass Beta");
        User adminA = fixtures.user(orgA.getId(), "Bypass Admin A", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "Bypass Admin B", "ORGANIZATION_ADMIN");
        String token = loginToken(adminA.getUsername(), fixtures.password());

        String username = "bypass_" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("organizationId", orgB.getId());
        body.put("username", username);
        body.put("password", "Create@12345");
        body.put("fullName", "Bypass User");
        body.put("email", null);
        body.put("phone", null);
        body.put("roles", Set.of("MANAGER"));

        performAuthed(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.organizationId").value(orgA.getId()));

        User created = fixtures.findByUsername(username);
        assertThat(created.getOrganizationId()).isEqualTo(orgA.getId());

        String tokenB = loginToken(adminB.getUsername(), fixtures.password());
        getAuthed(tokenB, "/api/v1/users/" + created.getId())
                .andExpect(status().isNotFound());
    }

    @Test
    void supplyingForeignOrganizationIdInQueryCannotWidenListScope() throws Exception {
        Organization orgA = fixtures.organization("Bypass Gamma");
        Organization orgB = fixtures.organization("Bypass Delta");
        User adminA = fixtures.user(orgA.getId(), "Bypass Admin C", "ORGANIZATION_ADMIN");
        User otherA = fixtures.user(orgA.getId(), "Bypass Other C", "MANAGER");
        User adminB = fixtures.user(orgB.getId(), "Bypass Admin D", "ORGANIZATION_ADMIN");
        String token = loginToken(adminA.getUsername(), fixtures.password());

        getAuthed(token, "/api/v1/users?organizationId=" + orgB.getId() + "&page=0&size=20")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.content[?(@.username == '%s')]"
                        .formatted(adminB.getUsername())).isEmpty())
                .andExpect(jsonPath("$.data.content[*].organizationId")
                        .value(org.hamcrest.Matchers.everyItem(
                                org.hamcrest.Matchers.is(orgA.getId().intValue()))));
    }

    @Test
    void supplyingForeignDealerIdCannotLinkUserToAnotherOrganizationsDealer() throws Exception {
        Organization orgA = fixtures.organization("Bypass Epsilon");
        Organization orgB = fixtures.organization("Bypass Zeta");
        Dealer dealerB = fixtures.dealer(orgB.getId(), "Foreign Dealer");
        User adminA = fixtures.user(orgA.getId(), "Bypass Admin E", "ORGANIZATION_ADMIN");
        String token = loginToken(adminA.getUsername(), fixtures.password());

        String username = "bypass_" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", username);
        body.put("password", "Create@12345");
        body.put("fullName", "Bypass Link");
        body.put("email", null);
        body.put("phone", null);
        body.put("roles", Set.of("DEALER"));
        body.put("dealerId", dealerB.getId());

        performAuthed(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest());
    }

    @Test
    void expiredTokenReturns401() throws Exception {
        long now = System.currentTimeMillis();
        String expired = Jwts.builder()
                .issuer(jwtIssuer)
                .subject("expired-user")
                .issuedAt(new Date(now - 10_000))
                .expiration(new Date(now - 5_000))
                .claim("uid", 999L)
                .signWith(secretKey())
                .compact();

        getAuthed(expired, "/api/v1/auth/me")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void tamperedTokenReturns401() throws Exception {
        Organization org = fixtures.organization("Bypass Eta");
        User admin = fixtures.user(org.getId(), "Bypass Admin F", "ORGANIZATION_ADMIN");
        String valid = loginToken(admin.getUsername(), fixtures.password());
        String tampered = valid.substring(0, valid.length() - 2) + "xx";

        getAuthed(tampered, "/api/v1/auth/me")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    private SecretKey secretKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }
}
