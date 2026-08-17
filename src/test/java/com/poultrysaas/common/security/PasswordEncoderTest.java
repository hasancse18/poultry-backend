package com.poultrysaas.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class PasswordEncoderTest {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(10);

    @Test
    void hashMatchesRawPassword() {
        String hash = encoder.encode("Secret@123");
        assertThat(hash).startsWith("$2");
        assertThat(hash).isNotEqualTo("Secret@123");
        assertThat(encoder.matches("Secret@123", hash)).isTrue();
    }

    @Test
    void hashRejectsWrongPassword() {
        String hash = encoder.encode("Secret@123");
        assertThat(encoder.matches("Wrong@123", hash)).isFalse();
    }

    @Test
    void samePasswordProducesDifferentHashes() {
        String hash1 = encoder.encode("Secret@123");
        String hash2 = encoder.encode("Secret@123");
        assertThat(hash1).isNotEqualTo(hash2);
    }
}
