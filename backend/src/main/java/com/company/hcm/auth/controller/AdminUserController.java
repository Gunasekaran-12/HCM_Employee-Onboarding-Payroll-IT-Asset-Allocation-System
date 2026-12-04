package com.company.hcm.auth.controller;

import com.company.hcm.auth.dto.AuthDto;
import com.company.hcm.auth.entity.LoginHistory;
import com.company.hcm.auth.service.AdminUserService;
import com.company.hcm.common.response.ApiResponse;
import com.company.hcm.common.response.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
@Tag(name = "Admin User & Role Management", description = "SUPER_ADMIN endpoints for provisioning users, assigning RBAC roles, locking/unlocking accounts, and inspecting login history")
public class AdminUserController {

    private final AdminUserService adminUserService;

    @GetMapping
    @Operation(summary = "List enterprise users")
    public ResponseEntity<ApiResponse<PagedResponse<AuthDto.UserSummaryDto>>> listUsers(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PagedResponse<AuthDto.UserSummaryDto> users = adminUserService.listUsers(
                search, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        return ResponseEntity.ok(ApiResponse.ok(users));
    }

    @PostMapping
    @Operation(summary = "Create a new system user with assigned roles")
    public ResponseEntity<ApiResponse<AuthDto.UserSummaryDto>> createUser(
            @Valid @RequestBody AuthDto.CreateUserRequest request
    ) {
        AuthDto.UserSummaryDto created = adminUserService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("User provisioned successfully.", created));
    }

    @PutMapping("/{id}/roles")
    @Operation(summary = "Assign RBAC roles to a user")
    public ResponseEntity<ApiResponse<AuthDto.UserSummaryDto>> updateRoles(
            @PathVariable String id,
            @Valid @RequestBody AuthDto.UpdateUserRolesRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("User roles updated.", adminUserService.updateUserRoles(id, request)));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate, deactivate, or unlock a user account")
    public ResponseEntity<ApiResponse<AuthDto.UserSummaryDto>> updateStatus(
            @PathVariable String id,
            @RequestBody AuthDto.UpdateUserStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("User status updated.", adminUserService.updateUserStatus(id, request)));
    }

    @GetMapping("/login-history")
    @Operation(summary = "Inspect security login attempt history")
    public ResponseEntity<ApiResponse<PagedResponse<LoginHistory>>> loginHistory(
            @RequestParam(required = false) String email,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminUserService.getLoginHistory(email, PageRequest.of(page, size))));
    }
}
