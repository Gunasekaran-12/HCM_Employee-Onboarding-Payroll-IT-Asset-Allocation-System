package com.company.hcm.auth.service;

import com.company.hcm.audit.service.AuditService;
import com.company.hcm.auth.dto.AuthDto;
import com.company.hcm.auth.entity.LoginHistory;
import com.company.hcm.auth.entity.Role;
import com.company.hcm.auth.entity.User;
import com.company.hcm.auth.repository.LoginHistoryRepository;
import com.company.hcm.auth.repository.RefreshTokenRepository;
import com.company.hcm.auth.repository.RoleRepository;
import com.company.hcm.auth.repository.UserRepository;
import com.company.hcm.common.exception.BusinessException;
import com.company.hcm.common.exception.ConflictException;
import com.company.hcm.common.exception.ResourceNotFoundException;
import com.company.hcm.common.response.PagedResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final LoginHistoryRepository loginHistoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public PagedResponse<AuthDto.UserSummaryDto> listUsers(String search, Pageable pageable) {
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        Page<User> page = userRepository.searchUsers(normalizedSearch, pageable);
        return PagedResponse.from(page, authService::toUserSummary);
    }

    @Transactional
    public AuthDto.UserSummaryDto createUser(AuthDto.CreateUserRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("A user account already exists with email: " + email);
        }

        Set<Role> assignedRoles = resolveRoles(request.getRoles());

        User user = User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .phone(request.getPhone())
                .active(true)
                .accountLocked(false)
                .roles(assignedRoles)
                .build();

        User saved = userRepository.save(user);
        auditService.record("ADMIN_CREATE_USER", "USER", saved.getId(),
                "Created user " + saved.getEmail() + " with roles " + request.getRoles());

        return authService.toUserSummary(saved);
    }

    @Transactional
    public AuthDto.UserSummaryDto updateUserRoles(String userId, AuthDto.UpdateUserRolesRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        Set<Role> newRoles = resolveRoles(request.getRoles());
        user.setRoles(newRoles);
        User updated = userRepository.save(user);

        auditService.record("ADMIN_UPDATE_ROLES", "USER", updated.getId(),
                "Updated roles for " + updated.getEmail() + " to " + request.getRoles());

        return authService.toUserSummary(updated);
    }

    @Transactional
    public AuthDto.UserSummaryDto updateUserStatus(String userId, AuthDto.UpdateUserStatusRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        if (request.getActive() != null) {
            user.setActive(request.getActive());
            if (!request.getActive()) {
                refreshTokenRepository.revokeAllForUser(user.getId(), LocalDateTime.now());
            }
        }
        if (Boolean.TRUE.equals(request.getUnlock())) {
            user.setAccountLocked(false);
            user.setLockedUntil(null);
            user.setFailedLoginAttempts(0);
        }

        User updated = userRepository.save(user);
        auditService.record("ADMIN_UPDATE_USER_STATUS", "USER", updated.getId(),
                "Updated status for " + updated.getEmail() + " (active=" + updated.isActive() + ", locked=" + updated.isAccountLocked() + ")");

        return authService.toUserSummary(updated);
    }

    @Transactional(readOnly = true)
    public PagedResponse<LoginHistory> getLoginHistory(String email, Pageable pageable) {
        Page<LoginHistory> page = (email != null && !email.isBlank())
                ? loginHistoryRepository.findByEmailOrderByAttemptedAtDesc(email.trim().toLowerCase(), pageable)
                : loginHistoryRepository.findAllByOrderByAttemptedAtDesc(pageable);
        return PagedResponse.from(page);
    }

    private Set<Role> resolveRoles(Set<String> roleNames) {
        Set<Role> resolved = new HashSet<>();
        for (String name : roleNames) {
            Role role = roleRepository.findByName(name.trim().toUpperCase())
                    .orElseThrow(() -> new BusinessException("Unsupported role: " + name));
            resolved.add(role);
        }
        return resolved;
    }
}
