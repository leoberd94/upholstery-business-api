package com.fechup.config;

import com.squareup.square.SquareClient;
import com.squareup.square.core.Environment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class SquareConfig {

    @Value("${square.access.token}")
    private String accessToken;

    @Value("${square.location.id}")
    private String locationId;

    @Value("${square.environment}")
    private String environment;

    @Bean
    public SquareClient squareClient() {
        Environment env = "production".equalsIgnoreCase(environment)
                ? Environment.PRODUCTION
                : Environment.SANDBOX;

        SquareClient client = SquareClient.builder()
                .token(accessToken)
                .environment(env)
                .build();

        log.info("Square Client configurado en modo {}", env);
        return client;
    }

    @Bean
    public String squareLocationId() {
        return locationId;
    }
}