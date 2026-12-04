package com.company.hcm.security;

import com.company.hcm.config.AppProperties;
import com.company.hcm.security.jwt.JwtTokenProvider;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenProviderTest {

    private JwtTokenProvider buildProvider(String secret, long expMs, String issuer, String audience) {
        AppProperties props = new AppProperties();
        props.getJwt().setSecret(secret);
        props.getJwt().setAccessTokenExpirationMs(expMs);
        props.getJwt().setIssuer(issuer);
        props.getJwt().setAudience(audience);
        return new JwtTokenProvider(props);
    }

    @Test
    void generatesAndValidatesTokenWithClaims() {
        JwtTokenProvider provider = buildProvider(
                "VGVzdE9ubHlKV1RTZWNyZXRLZXlGb3JIQ01FbnRlcnByaXNlVGVzdFN1aXRlMjAyNk9yYWNsZUFuZE15U1FM",
                900_000L,
                "hcm-enterprise",
                "hcm-clients"
        );

        String token = provider.generateAccessToken("usr-123", "hr.admin@hcm.com", List.of("HR_ADMIN", "EMPLOYEE"));

        assertThat(provider.validateToken(token)).isTrue();
        assertThat(provider.getEmail(token)).isEqualTo("hr.admin@hcm.com");
        assertThat(provider.getUserId(token)).isEqualTo("usr-123");
        assertThat(provider.getRoles(token)).containsExactly("HR_ADMIN", "EMPLOYEE");
    }

    @Test
    void rejectsTamperedOrExpiredOrWrongIssuerToken() {
        JwtTokenProvider provider = buildProvider(
                "VGVzdE9ubHlKV1RTZWNyZXRLZXlGb3JIQ01FbnRlcnByaXNlVGVzdFN1aXRlMjAyNk9yYWNsZUFuZE15U1FM",
                900_000L,
                "hcm-enterprise",
                "hcm-clients"
        );

        String valid = provider.generateAccessToken("usr-1", "a@hcm.com", List.of("EMPLOYEE"));
        String tampered = valid.substring(0, valid.length() - 3) + "xyz";
        assertThat(provider.validateToken(tampered)).isFalse();
        assertThat(provider.validateToken("")).isFalse();

        // Wrong issuer rejection
        JwtTokenProvider wrongIssuer = buildProvider(
                "VGVzdE9ubHlKV1RTZWNyZXRLZXlGb3JIQ01FbnRlcnByaXNlVGVzdFN1aXRlMjAyNk9yYWNsZUFuZE15U1FM",
                900_000L,
                "other-issuer",
                "hcm-clients"
        );
        assertThat(wrongIssuer.validateToken(valid)).isFalse();

        // Expired token rejection
        JwtTokenProvider expiredProvider = buildProvider(
                "VGVzdE9ubHlKV1RTZWNyZXRLZXlGb3JIQ01FbnRlcnByaXNlVGVzdFN1aXRlMjAyNk9yYWNsZUFuZE15U1FM",
                -5_000L,
                "hcm-enterprise",
                "hcm-clients"
        );
        String expiredToken = expiredProvider.generateAccessToken("usr-1", "a@hcm.com", List.of("EMPLOYEE"));
        assertThat(expiredProvider.validateToken(expiredToken)).isFalse();
    }

    @Test
    void throwsWhenSecretMissing() {
        JwtTokenProvider missingSecret = buildProvider("", 900_000L, "hcm-enterprise", "hcm-clients");
        assertThatThrownBy(() -> missingSecret.generateAccessToken("u", "e@hcm.com", List.of("EMPLOYEE")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
    }
}
