package com.company.hcm.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * Ensures local development runs ('dev' profile) always have a strong cryptographic
 * signing key even if JWT_SECRET was omitted from the shell environment.
 * Production ('prod') still requires an explicit JWT_SECRET environment variable.
 */
@Configuration
@Profile("dev")
@RequiredArgsConstructor
@Slf4j
public class DevJwtInitializer {

    private final AppProperties appProperties;

    @PostConstruct
    public void ensureDevJwtSecret() {
        String current = appProperties.getJwt().getSecret();
        if (!StringUtils.hasText(current) || current.contains("CHANGE_ME")) {
            byte[] keyBytes = new byte[64];
            new SecureRandom().nextBytes(keyBytes);
            appProperties.getJwt().setSecret(Base64.getEncoder().encodeToString(keyBytes));
            log.warn("JWT_SECRET was not set for 'dev' profile; generated an ephemeral 512-bit key for this session. " +
                    "Set JWT_SECRET in .env to persist tokens across backend restarts.");
        }
    }
}
