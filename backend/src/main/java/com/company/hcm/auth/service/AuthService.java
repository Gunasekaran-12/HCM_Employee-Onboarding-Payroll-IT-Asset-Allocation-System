package com.company.hcm.auth.service;

import com.company.hcm.audit.service.AuditService;
import com.company.hcm.auth.dto.AuthDto;
import com.company.hcm.auth.entity.*;
import com.company.hcm.auth.repository.*;
import com.company.hcm.common.exception.BusinessException;
import com.company.hcm.common.exception.ResourceNotFoundException;
import com.company.hcm.common.exception.UnauthorizedException;
import com.company.hcm.common.util.HashUtil;
import com.company.hcm.config.AppProperties;
import com.company.hcm.security.jwt.JwtTokenProvider;
import com.company.hcm.security.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final LoginHistoryRepository loginHistoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AppProperties appProperties;
    private final AuditService auditService;

    public record LoginResult(AuthDto.AuthResponse response, String rawRefreshToken) {}
    public record RefreshResult(AuthDto.AuthResponse response, String rawRefreshToken) {}

    @Transactional(noRollbackFor = {UnauthorizedException.class, BusinessException.class})
    public LoginResult login(AuthDto.LoginRequest request, String ipAddress, String userAgent) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmailWithRoles(normalizedEmail).orElse(null);

        if (user == null) {
            recordLoginAttempt(null, normalizedEmail, false, "User not found", ipAddress, userAgent);
            throw new UnauthorizedException("Invalid email or password.");
        }

        if (!user.isActive()) {
            recordLoginAttempt(user.getId(), normalizedEmail, false, "Account deactivated", ipAddress, userAgent);
            throw new BusinessException("Your account has been deactivated. Contact an administrator.", HttpStatus.FORBIDDEN);
        }

        if (user.isAccountLocked()) {
            if (user.getLockedUntil() != null && LocalDateTime.now().isAfter(user.getLockedUntil())) {
                user.setAccountLocked(false);
                user.setFailedLoginAttempts(0);
                user.setLockedUntil(null);
            } else {
                recordLoginAttempt(user.getId(), normalizedEmail, false, "Account locked", ipAddress, userAgent);
                throw new BusinessException("Account is temporarily locked due to multiple failed login attempts.", HttpStatus.LOCKED);
            }
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= appProperties.getSecurity().getMaxFailedAttempts()) {
                user.setAccountLocked(true);
                user.setLockedUntil(LocalDateTime.now().plusMinutes(appProperties.getSecurity().getLockDurationMinutes()));
                auditService.recordExplicit("ACCOUNT_LOCKED", user.getId(), user.getEmail(), user.getPrimaryRoleName(),
                        "USER", user.getId(), "Account locked after " + attempts + " failed login attempts.", ipAddress);
            }
            userRepository.save(user);
            recordLoginAttempt(user.getId(), normalizedEmail, false, "Invalid password", ipAddress, userAgent);
            throw new UnauthorizedException("Invalid email or password.");
        }

        // Reset failed login counter and record success
        user.setFailedLoginAttempts(0);
        user.setAccountLocked(false);
        user.setLockedUntil(null);
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        recordLoginAttempt(user.getId(), normalizedEmail, true, null, ipAddress, userAgent);

        List<String> roleNames = user.getRoles().stream().map(Role::getName).sorted().toList();
        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail(), roleNames);

        String rawRefreshToken = HashUtil.generateSecureToken(48);
        String tokenHash = HashUtil.sha256(rawRefreshToken);
        RefreshToken refreshEntity = RefreshToken.builder()
                .userId(user.getId())
                .tokenHash(tokenHash)
                .familyId(UUID.randomUUID().toString())
                .expiresAt(LocalDateTime.now().plusSeconds(appProperties.getJwt().getRefreshTokenExpirationMs() / 1000))
                .revoked(false)
                .ipAddress(ipAddress)
                .userAgent(truncate(userAgent, 255))
                .build();
        refreshTokenRepository.save(refreshEntity);

        auditService.recordExplicit("USER_LOGIN", user.getId(), user.getEmail(), user.getPrimaryRoleName(),
                "USER", user.getId(), "Successful authentication session initiated.", ipAddress);

        AuthDto.AuthResponse authResponse = AuthDto.AuthResponse.builder()
                .user(toUserSummary(user))
                .tokens(AuthDto.AuthTokensDto.builder()
                        .accessToken(accessToken)
                        .expiresIn(appProperties.getJwt().getAccessTokenExpirationMs())
                        .build())
                .build();

        return new LoginResult(authResponse, rawRefreshToken);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public RefreshResult refresh(String rawRefreshToken, String ipAddress, String userAgent) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("Refresh token is missing.");
        }

        String tokenHash = HashUtil.sha256(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token."));

        if (existing.isRevoked()) {
            // Reuse detected: compromise indicator -> revoke entire token family immediately
            refreshTokenRepository.revokeFamily(existing.getFamilyId(), LocalDateTime.now());
            auditService.recordExplicit("REFRESH_TOKEN_REUSE_DETECTED", existing.getUserId(), existing.getUserId(),
                    "SECURITY", "REFRESH_TOKEN", existing.getFamilyId(),
                    "Revoked entire session family due to rotated refresh token reuse.", ipAddress);
            throw new UnauthorizedException("Refresh token reuse detected. Session family has been revoked.");
        }

        if (existing.isExpired()) {
            existing.setRevoked(true);
            existing.setRevokedAt(LocalDateTime.now());
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("Refresh token has expired. Please sign in again.");
        }

        User user = userRepository.findById(existing.getUserId())
                .orElseThrow(() -> new UnauthorizedException("Associated user account no longer exists."));

        if (!user.isActive() || user.isCurrentlyLocked()) {
            refreshTokenRepository.revokeFamily(existing.getFamilyId(), LocalDateTime.now());
            throw new UnauthorizedException("User account is disabled or locked.");
        }

        // Rotate token cleanly
        String newRawRefreshToken = HashUtil.generateSecureToken(48);
        String newHash = HashUtil.sha256(newRawRefreshToken);

        existing.setRevoked(true);
        existing.setRevokedAt(LocalDateTime.now());
        existing.setReplacedByHash(newHash);
        refreshTokenRepository.save(existing);

        RefreshToken nextToken = RefreshToken.builder()
                .userId(user.getId())
                .tokenHash(newHash)
                .familyId(existing.getFamilyId())
                .expiresAt(LocalDateTime.now().plusSeconds(appProperties.getJwt().getRefreshTokenExpirationMs() / 1000))
                .revoked(false)
                .ipAddress(ipAddress)
                .userAgent(truncate(userAgent, 255))
                .build();
        refreshTokenRepository.save(nextToken);

        List<String> roleNames = user.getRoles().stream().map(Role::getName).sorted().toList();
        String newAccessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail(), roleNames);

        AuthDto.AuthResponse authResponse = AuthDto.AuthResponse.builder()
                .user(toUserSummary(user))
                .tokens(AuthDto.AuthTokensDto.builder()
                        .accessToken(newAccessToken)
                        .expiresIn(appProperties.getJwt().getAccessTokenExpirationMs())
                        .build())
                .build();

        return new RefreshResult(authResponse, newRawRefreshToken);
    }

    @Transactional
    public void logout(String rawRefreshToken, UserPrincipal principal, String ipAddress) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            String hash = HashUtil.sha256(rawRefreshToken);
            refreshTokenRepository.findByTokenHash(hash).ifPresent(rt -> {
                rt.setRevoked(true);
                rt.setRevokedAt(LocalDateTime.now());
                refreshTokenRepository.save(rt);
            });
        }
        if (principal != null) {
            auditService.recordExplicit("USER_LOGOUT", principal.getId(), principal.getEmail(), principal.getPrimaryRole(),
                    "USER", principal.getId(), "User logged out and refresh token revoked.", ipAddress);
        }
    }

    @Transactional
    public void logoutAll(UserPrincipal principal, String ipAddress) {
        if (principal == null) {
            throw new UnauthorizedException("Authentication required.");
        }
        int count = refreshTokenRepository.revokeAllForUser(principal.getId(), LocalDateTime.now());
        auditService.recordExplicit("USER_LOGOUT_ALL", principal.getId(), principal.getEmail(), principal.getPrimaryRole(),
                "USER", principal.getId(), "Revoked all active sessions (" + count + " tokens).", ipAddress);
    }

    @Transactional
    public void changePassword(UserPrincipal principal, AuthDto.ChangePasswordRequest request, String ipAddress) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Current password is incorrect.", HttpStatus.BAD_REQUEST);
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllForUser(user.getId(), LocalDateTime.now());

        auditService.recordExplicit("PASSWORD_CHANGED", user.getId(), user.getEmail(), user.getPrimaryRoleName(),
                "USER", user.getId(), "Password updated and active sessions invalidated.", ipAddress);
    }

    @Transactional
    public String initiateForgotPassword(String email, String ipAddress) {
        String normalized = email.trim().toLowerCase();
        User user = userRepository.findByEmail(normalized).orElse(null);
        if (user == null || !user.isActive()) {
            // Return null without revealing account existence
            return null;
        }

        String rawToken = HashUtil.generateSecureToken(32);
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .userId(user.getId())
                .tokenHash(HashUtil.sha256(rawToken))
                .expiresAt(LocalDateTime.now().plusMinutes(15))
                .used(false)
                .build();
        passwordResetTokenRepository.save(resetToken);

        auditService.recordExplicit("PASSWORD_RESET_REQUESTED", user.getId(), user.getEmail(), user.getPrimaryRoleName(),
                "USER", user.getId(), "Generated password reset token (15m TTL).", ipAddress);
        return rawToken;
    }

    @Transactional
    public void resetPassword(AuthDto.ResetPasswordRequest request, String ipAddress) {
        String hash = HashUtil.sha256(request.getToken());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BusinessException("Invalid or expired password reset token.", HttpStatus.BAD_REQUEST));

        if (resetToken.isUsed() || resetToken.isExpired()) {
            throw new BusinessException("Password reset token has already been used or expired.", HttpStatus.BAD_REQUEST);
        }

        User user = userRepository.findById(resetToken.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setAccountLocked(false);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);
        refreshTokenRepository.revokeAllForUser(user.getId(), LocalDateTime.now());

        auditService.recordExplicit("PASSWORD_RESET_COMPLETED", user.getId(), user.getEmail(), user.getPrimaryRoleName(),
                "USER", user.getId(), "Password reset successfully via token.", ipAddress);
    }

    @Transactional(readOnly = true)
    public AuthDto.UserSummaryDto getCurrentUser(UserPrincipal principal) {
        User user = userRepository.findByEmailWithRoles(principal.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
        return toUserSummary(user);
    }

    public AuthDto.UserSummaryDto toUserSummary(User user) {
        List<String> roles = user.getRoles().stream().map(Role::getName).sorted().toList();
        return AuthDto.UserSummaryDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(roles.isEmpty() ? "EMPLOYEE" : roles.get(0))
                .roles(roles)
                .phone(user.getPhone())
                .avatarUrl(user.getAvatarUrl())
                .active(user.isActive())
                .accountLocked(user.isCurrentlyLocked())
                .lastLoginAt(user.getLastLoginAt())
                .build();
    }

    private void recordLoginAttempt(String userId, String email, boolean success, String reason, String ip, String userAgent) {
        LoginHistory history = LoginHistory.builder()
                .userId(userId)
                .email(email)
                .success(success)
                .failureReason(reason)
                .ipAddress(ip)
                .userAgent(truncate(userAgent, 255))
                .build();
        loginHistoryRepository.save(history);
    }

    private String truncate(String val, int max) {
        if (val == null) return null;
        return val.length() <= max ? val : val.substring(0, max);
    }
}
