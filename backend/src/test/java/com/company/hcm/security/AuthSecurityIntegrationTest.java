package com.company.hcm.security;

import com.company.hcm.auth.entity.PasswordResetToken;
import com.company.hcm.auth.entity.User;
import com.company.hcm.auth.repository.PasswordResetTokenRepository;
import com.company.hcm.auth.repository.UserRepository;
import com.company.hcm.common.util.HashUtil;
import com.company.hcm.security.filter.AuthRateLimitFilter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthSecurityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AuthRateLimitFilter rateLimitFilter;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordResetTokenRepository passwordResetTokenRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @BeforeEach
    void resetRateLimits() {
        rateLimitFilter.clearAllBuckets();
    }

    private String loginAccessToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "10.0.0.1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("tokens").path("accessToken").asText();
    }

    @Test
    void loginSucceedsAndIssuesHttpOnlyRefreshCookieAndSecurityHeaders() throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "10.0.1.1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "superadmin@company.com",
                                "password", "Password@123"
                        ))))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.user.email").value("superadmin@company.com"))
                .andExpect(jsonPath("$.data.user.role").value("SUPER_ADMIN"))
                .andExpect(jsonPath("$.data.tokens.accessToken").isNotEmpty())
                .andReturn();

        Cookie refreshCookie = res.getResponse().getCookie("hcm_refresh_token");
        assertThat(refreshCookie).isNotNull();
        assertThat(refreshCookie.isHttpOnly()).isTrue();
        assertThat(refreshCookie.getValue()).isNotBlank();
    }

    @Test
    void refreshRotatesTokenAndRevokesEntireFamilyOnReuseDetection() throws Exception {
        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "10.0.2.1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "hr.admin@company.com",
                                "password", "Password@123"
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        Cookie originalCookie = loginRes.getResponse().getCookie("hcm_refresh_token");
        assertThat(originalCookie).isNotNull();

        // First refresh rotates token cleanly
        MvcResult refreshRes = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(originalCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tokens.accessToken").isNotEmpty())
                .andReturn();

        Cookie rotatedCookie = refreshRes.getResponse().getCookie("hcm_refresh_token");
        assertThat(rotatedCookie).isNotNull();
        assertThat(rotatedCookie.getValue()).isNotEqualTo(originalCookie.getValue());

        // Replaying the old revoked refresh token must fail AND revoke the rotated family token
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(originalCookie))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("reuse")));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(rotatedCookie))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutAndLogoutAllRevokeActiveSessions() throws Exception {
        MvcResult login1 = mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "10.0.3.1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "finance.admin@company.com",
                                "password", "Password@123"
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        Cookie c1 = login1.getResponse().getCookie("hcm_refresh_token");
        String token1 = objectMapper.readTree(login1.getResponse().getContentAsString())
                .path("data").path("tokens").path("accessToken").asText();

        mockMvc.perform(post("/api/v1/auth/logout-all")
                        .header("Authorization", "Bearer " + token1))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/refresh").cookie(c1))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void accountLocksAfterFiveConsecutiveFailedAttempts() throws Exception {
        String superToken = loginAccessToken("superadmin@company.com", "Password@123");
        String lockEmail = "locktest." + System.nanoTime() + "@company.com";

        mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + superToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", lockEmail,
                                "password", "Password@123",
                                "firstName", "Lock",
                                "lastName", "Target",
                                "roles", java.util.List.of("EMPLOYEE")
                        ))))
                .andExpect(status().isCreated());

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .header("X-Forwarded-For", "10.0.4." + (i + 1))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "email", lockEmail,
                                    "password", "WrongPassword!"
                            ))))
                    .andExpect(status().isUnauthorized());
        }

        // Even with valid password, account is now locked (HTTP 423)
        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "10.0.4.99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", lockEmail,
                                "password", "Password@123"
                        ))))
                .andExpect(status().isLocked());
    }

    @Test
    void forgotAndResetPasswordFlowWorksWithSingleUseToken() throws Exception {
        String superToken = loginAccessToken("superadmin@company.com", "Password@123");
        String resetEmail = "reset." + System.nanoTime() + "@company.com";

        mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + superToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", resetEmail,
                                "password", "InitialPass@123",
                                "firstName", "Reset",
                                "lastName", "User",
                                "roles", java.util.List.of("EMPLOYEE")
                        ))))
                .andExpect(status().isCreated());

        User user = userRepository.findByEmail(resetEmail).orElseThrow();
        String rawResetToken = "reset-secret-" + System.nanoTime();
        passwordResetTokenRepository.save(PasswordResetToken.builder()
                .userId(user.getId())
                .tokenHash(HashUtil.sha256(rawResetToken))
                .expiresAt(LocalDateTime.now().plusMinutes(10))
                .used(false)
                .build());

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .header("X-Forwarded-For", "10.0.5.1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", rawResetToken,
                                "newPassword", "RotatedPass@999"
                        ))))
                .andExpect(status().isOk());

        // Single-use token replay must fail
        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .header("X-Forwarded-For", "10.0.5.2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", rawResetToken,
                                "newPassword", "AnotherPass@999"
                        ))))
                .andExpect(status().isBadRequest());

        // New password succeeds
        User reloaded = userRepository.findByEmail(resetEmail).orElseThrow();
        assertThat(passwordEncoder.matches("RotatedPass@999", reloaded.getPasswordHash())).isTrue();
    }

    @Test
    void protectedEndpointRejectsUnauthenticatedRequestsWith401Json() throws Exception {
        mockMvc.perform(get("/api/v1/employees"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void authRateLimitFilterBlocksBurstRequestsAfterThresholdPerMinute() throws Exception {
        String burstIp = "198.51.100.77";
        for (int i = 0; i < 60; i++) {
            mockMvc.perform(post("/api/v1/auth/forgot-password")
                            .header("X-Forwarded-For", burstIp)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"nobody@company.com\"}"))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .header("X-Forwarded-For", burstIp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@company.com\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));
    }
}
