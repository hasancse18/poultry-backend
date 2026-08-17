package com.poultrysaas.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.poultrysaas.common.config.JwtProperties;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Set;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-0123456789abcdef0123456789abcdef";
    private static final String ISSUER = "poultrysaas";

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(new JwtProperties(SECRET, 60_000, ISSUER));
    }

    private UserPrincipal principal() {
        return UserPrincipal.builder()
                .id(42L)
                .username("dealer1")
                .fullName("Dealer One")
                .organizationId(7L)
                .dealerId(99L)
                .enabled(true)
                .roles(Set.of("DEALER", "ORGANIZATION_ADMIN"))
                .build();
    }

    @Test
    void generateAndParseTokenRoundTrip() {
        String token = jwtService.generateToken(principal());

        UserPrincipal parsed = jwtService.parsePrincipal(token);

        assertThat(parsed.getId()).isEqualTo(42L);
        assertThat(parsed.getUsername()).isEqualTo("dealer1");
        assertThat(parsed.getOrganizationId()).isEqualTo(7L);
        assertThat(parsed.getDealerId()).isEqualTo(99L);
        assertThat(parsed.getRoles()).containsExactlyInAnyOrder("DEALER", "ORGANIZATION_ADMIN");
        assertThat(parsed.isEnabled()).isTrue();
    }

    @Test
    void parseExpiredTokenFails() {
        long now = System.currentTimeMillis();
        String expired = Jwts.builder()
                .issuer(ISSUER)
                .subject("dealer1")
                .issuedAt(new Date(now - 10_000))
                .expiration(new Date(now - 5_000))
                .signWith(key())
                .compact();

        assertThatThrownBy(() -> jwtService.parsePrincipal(expired))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void parseTamperedTokenFails() {
        String token = jwtService.generateToken(principal());
        String tampered = token.substring(0, token.length() - 2) + "xx";

        assertThatThrownBy(() -> jwtService.parsePrincipal(tampered))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void parseTokenFromDifferentIssuerFails() {
        long now = System.currentTimeMillis();
        String otherIssuer = Jwts.builder()
                .issuer("someone-else")
                .subject("dealer1")
                .issuedAt(new Date(now))
                .expiration(new Date(now + 60_000))
                .signWith(key())
                .compact();

        assertThatThrownBy(() -> jwtService.parsePrincipal(otherIssuer))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void parseGarbageTokenFails() {
        assertThatThrownBy(() -> jwtService.parsePrincipal("not-a-jwt"))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void superAdminTokenHasNullOrganization() {
        UserPrincipal superAdmin = UserPrincipal.builder()
                .id(1L)
                .username("admin")
                .enabled(true)
                .roles(Set.of("SUPER_ADMIN"))
                .build();

        String token = jwtService.generateToken(superAdmin);
        UserPrincipal parsed = jwtService.parsePrincipal(token);

        assertThat(parsed.getOrganizationId()).isNull();
        assertThat(parsed.hasRole("SUPER_ADMIN")).isTrue();
    }

    private SecretKey key() {
        return Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    }
}
