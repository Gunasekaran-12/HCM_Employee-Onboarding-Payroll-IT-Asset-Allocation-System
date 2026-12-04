package com.company.hcm.dashboard.controller;

import com.company.hcm.common.response.ApiResponse;
import com.company.hcm.dashboard.dto.DashboardDto;
import com.company.hcm.dashboard.service.DashboardService;
import com.company.hcm.security.principal.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard & Analytics", description = "Real-time role-scoped KPI metrics and analytics")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/stats")
    @Operation(summary = "Role-aware dashboard summary metrics")
    public ResponseEntity<ApiResponse<DashboardDto>> getStats(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal != null && !principal.hasAnyRole(
                "SUPER_ADMIN", "HR_ADMIN", "HR_MANAGER", "FINANCE_ADMIN", "FINANCE_MANAGER", "IT_ADMIN", "IT_SUPPORT")) {
            return ResponseEntity.ok(ApiResponse.ok(dashboardService.getEmployeeSelfStats(principal)));
        }
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getOrganizationStats()));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Super Admin executive dashboard")
    public ResponseEntity<ApiResponse<DashboardDto>> adminDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getOrganizationStats()));
    }

    @GetMapping("/hr")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER')")
    @Operation(summary = "HR leadership dashboard")
    public ResponseEntity<ApiResponse<DashboardDto>> hrDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getOrganizationStats()));
    }

    @GetMapping("/finance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'FINANCE_ADMIN', 'FINANCE_MANAGER')")
    @Operation(summary = "Finance & payroll dashboard")
    public ResponseEntity<ApiResponse<DashboardDto>> financeDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getOrganizationStats()));
    }

    @GetMapping("/it")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'IT_ADMIN', 'IT_SUPPORT')")
    @Operation(summary = "IT infrastructure & assets dashboard")
    public ResponseEntity<ApiResponse<DashboardDto>> itDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getOrganizationStats()));
    }

    @GetMapping("/employee")
    @Operation(summary = "Employee self-service personal dashboard")
    public ResponseEntity<ApiResponse<DashboardDto>> employeeDashboard(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getEmployeeSelfStats(principal)));
    }
}
