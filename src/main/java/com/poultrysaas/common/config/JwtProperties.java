package com.poultrysaas.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, long expirationMs, String issuer) {

    /**
     * A secret that has shipped in the repository or is a well-known example
     * value must never be accepted in any environment.
     */
    private static final String KNOWN_INSECURE_SECRET = "dev-only-change-me-0123456789abcdef0123456789abcdef";

    public JwtProperties {
        if (secret == null || secret.isBlank() || secret.getBytes().length < 32) {
            throw new IllegalStateException(
                    "app.jwt.secret must be a non-empty value of at least 32 bytes. Set JWT_SECRET in the environment.");
        }
        if (KNOWN_INSECURE_SECRET.equals(secret)) {
            throw new IllegalStateException(
                    "app.jwt.secret is set to a known insecure default value. Set a unique JWT_SECRET in the environment.");
        }
        if (expirationMs <= 0) {
            throw new IllegalStateException("app.jwt.expiration-ms must be positive");
        }
    }
}
