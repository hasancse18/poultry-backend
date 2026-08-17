package com.poultrysaas.common.security;

import com.poultrysaas.common.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    public static final String CLAIM_USER_ID = "uid";
    public static final String CLAIM_ORGANIZATION = "org";
    public static final String CLAIM_ROLES = "roles";
    public static final String CLAIM_DEALER = "did";
    public static final String CLAIM_FARMER = "fid";

    private final JwtProperties properties;
    private final SecretKey key;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        this.key = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(UserPrincipal principal) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .issuer(properties.issuer())
                .subject(principal.getUsername())
                .issuedAt(new Date(now))
                .expiration(new Date(now + properties.expirationMs()))
                .claim(CLAIM_USER_ID, principal.getId())
                .claim(CLAIM_ORGANIZATION, principal.getOrganizationId())
                .claim(CLAIM_ROLES, List.copyOf(principal.getRoles()))
                .claim(CLAIM_DEALER, principal.getDealerId())
                .claim(CLAIM_FARMER, principal.getFarmerId())
                .signWith(key)
                .compact();
    }

    /**
     * Parses and validates a token. Throws {@link JwtException} on any
     * invalid/expired/tampered token or issuer mismatch.
     */
    public UserPrincipal parsePrincipal(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .requireIssuer(properties.issuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Long userId = claims.get(CLAIM_USER_ID, Long.class);
        String username = claims.getSubject();
        Long organizationId = claims.get(CLAIM_ORGANIZATION, Long.class);
        Long dealerId = claims.get(CLAIM_DEALER, Long.class);
        Long farmerId = claims.get(CLAIM_FARMER, Long.class);

        @SuppressWarnings("unchecked")
        List<String> roles = claims.get(CLAIM_ROLES, List.class);

        Set<String> roleSet = roles == null ? Set.of() : new HashSet<>(roles);

        return UserPrincipal.builder()
                .id(userId)
                .username(username)
                .organizationId(organizationId)
                .dealerId(dealerId)
                .farmerId(farmerId)
                .enabled(true)
                .roles(roleSet)
                .build();
    }
}
