package com.poultrysaas.common.config;

import java.math.RoundingMode;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    @Bean
    public RoundingMode moneyRoundingMode() {
        return RoundingMode.HALF_UP;
    }
}
