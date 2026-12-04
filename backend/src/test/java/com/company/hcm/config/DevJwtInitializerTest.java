package com.company.hcm.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DevJwtInitializerTest {

    @Test
    void populatesStrongEphemeralSecretWhenBlankInDev() {
        AppProperties props = new AppProperties();
        props.getJwt().setSecret("");

        DevJwtInitializer initializer = new DevJwtInitializer(props);
        initializer.ensureDevJwtSecret();

        assertThat(props.getJwt().getSecret()).isNotBlank();
        assertThat(props.getJwt().getSecret().length()).isGreaterThanOrEqualTo(64);
    }

    @Test
    void preservesExplicitlyConfiguredSecret() {
        AppProperties props = new AppProperties();
        props.getJwt().setSecret("my-explicit-dev-secret-value-at-least-32-chars");

        DevJwtInitializer initializer = new DevJwtInitializer(props);
        initializer.ensureDevJwtSecret();

        assertThat(props.getJwt().getSecret()).isEqualTo("my-explicit-dev-secret-value-at-least-32-chars");
    }
}
