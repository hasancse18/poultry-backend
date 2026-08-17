package com.poultrysaas.common.config;

import com.poultrysaas.common.security.SecurityUtils;
import java.time.Clock;
import java.util.Optional;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
public class AuditConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public AuditorAware<String> auditorAware() {
        return () -> SecurityUtils.currentPrincipal()
                .map(principal -> principal.getUsername())
                .or(() -> Optional.of("system"));
    }
}
