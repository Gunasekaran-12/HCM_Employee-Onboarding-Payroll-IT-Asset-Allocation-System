package com.company.hcm.auth.controller;

import com.company.hcm.auth.dto.AuthDto;
import com.company.hcm.auth.service.AuthService;
import com.company.hcm.common.response.ApiResponse;
import com.company.hcm.config.AppProperties;
import com.company.hcm.security.principal.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "JWT authentication, refresh token rotation, session revocation, and password management")
public class AuthController {

    private final AuthService authService;
    private final AppProperties appProperties;

    @PostMapping("/login")
    @Operation(summary = "Authenticate user credentials and issue JWT access + HttpOnly refresh cookie")
    public ResponseEntity<ApiResponse<AuthDto.AuthResponse>> login(
            @Valid @RequestBody AuthDto.LoginRequest request,
            HttpServletRequest servletRequest
    ) {
        AuthService.LoginResult result = authService.login(
                request,
                extractIp(servletRequest),
                servletRequest.getHeader("User-Agent")
        );

        ResponseCookie cookie = buildRefreshCookie(result.rawRefreshToken(),
                Duration.ofMillis(appProperties.getJwt().getRefreshTokenExpirationMs()));

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.ok("Login successful", result.response()));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token and issue a fresh short-lived access token")
    public ResponseEntity<ApiResponse<AuthDto.AuthResponse>> refresh(
            @CookieValue(name = "hcm_refresh_token", required = false) String cookieRefreshToken,
            @RequestBody(required = false) AuthDto.RefreshRequest body,
            HttpServletRequest servletRequest
    ) {
        String token = (cookieRefreshToken != null && !cookieRefreshToken.isBlank())
                ? cookieRefreshToken
                : (body != null ? body.getRefreshToken() : null);

        AuthService.RefreshResult result = authService.refresh(
                token,
                extractIp(servletRequest),
                servletRequest.getHeader("User-Agent")
        );

        ResponseCookie cookie = buildRefreshCookie(result.rawRefreshToken(),
                Duration.ofMillis(appProperties.getJwt().getRefreshTokenExpirationMs()));

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.ok("Session refreshed", result.response()));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke current refresh token and clear session cookie")
    public ResponseEntity<ApiResponse<Void>> logout(
            @CookieValue(name = "hcm_refresh_token", required = false) String cookieRefreshToken,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest servletRequest
    ) {
        authService.logout(cookieRefreshToken, principal, extractIp(servletRequest));
        ResponseCookie expiredCookie = buildRefreshCookie("", Duration.ZERO);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, expiredCookie.toString())
                .body(ApiResponse.ok("Logged out successfully.", null));
    }

    @PostMapping("/logout-all")
    @Operation(summary = "Revoke all refresh tokens across all devices for authenticated user")
    public ResponseEntity<ApiResponse<Void>> logoutAll(
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest servletRequest
    ) {
        authService.logoutAll(principal, extractIp(servletRequest));
        ResponseCookie expiredCookie = buildRefreshCookie("", Duration.ZERO);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, expiredCookie.toString())
                .body(ApiResponse.ok("All active sessions revoked.", null));
    }

    @PostMapping("/change-password")
    @Operation(summary = "Change password for authenticated user")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody AuthDto.ChangePasswordRequest request,
            HttpServletRequest servletRequest
    ) {
        authService.changePassword(principal, request, extractIp(servletRequest));
        ResponseCookie expiredCookie = buildRefreshCookie("", Duration.ZERO);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, expiredCookie.toString())
                .body(ApiResponse.ok("Password changed successfully. Please sign in again.", null));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request a password reset token")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @Valid @RequestBody AuthDto.ForgotPasswordRequest request,
            HttpServletRequest servletRequest
    ) {
        authService.initiateForgotPassword(request.getEmail(), extractIp(servletRequest));
        return ResponseEntity.ok(ApiResponse.ok("If an active account matches that email, password reset instructions have been initiated.", null));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset user password using a valid one-time token")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody AuthDto.ResetPasswordRequest request,
            HttpServletRequest servletRequest
    ) {
        authService.resetPassword(request, extractIp(servletRequest));
        return ResponseEntity.ok(ApiResponse.ok("Password has been reset successfully.", null));
    }

    @GetMapping("/me")
    @Operation(summary = "Get current authenticated user profile and roles")
    public ResponseEntity<ApiResponse<AuthDto.UserSummaryDto>> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(authService.getCurrentUser(principal)));
    }

    private ResponseCookie buildRefreshCookie(String value, Duration maxAge) {
        return ResponseCookie.from(appProperties.getJwt().getCookieName(), value)
                .httpOnly(true)
                .secure(appProperties.getJwt().isCookieSecure())
                .path("/api/v1/auth")
                .maxAge(maxAge)
                .sameSite("Lax")
                .build();
    }

    private String extractIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
