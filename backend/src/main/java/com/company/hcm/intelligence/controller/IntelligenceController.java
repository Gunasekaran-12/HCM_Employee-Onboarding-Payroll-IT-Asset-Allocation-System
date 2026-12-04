package com.company.hcm.intelligence.controller;

import com.company.hcm.common.response.ApiResponse;
import com.company.hcm.intelligence.dto.IntelligenceDto;
import com.company.hcm.intelligence.entity.EmployeeCertification;
import com.company.hcm.intelligence.entity.SkillCatalog;
import com.company.hcm.intelligence.service.AssetIntelligenceService;
import com.company.hcm.intelligence.service.PayrollIntelligenceService;
import com.company.hcm.intelligence.service.WorkforceIntelligenceService;
import com.company.hcm.security.principal.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/intelligence")
@RequiredArgsConstructor
@Tag(name = "Enterprise Intelligence Engines", description = "Explainable Payroll Variance & Simulation, Asset TCO/Depreciation, and Workforce Skills Intelligence")
public class IntelligenceController {

    private final PayrollIntelligenceService payrollIntelligenceService;
    private final AssetIntelligenceService assetIntelligenceService;
    private final WorkforceIntelligenceService workforceIntelligenceService;

    // ---------------- Payroll Intelligence ----------------

    @GetMapping("/payroll/overview")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'FINANCE_ADMIN', 'FINANCE_MANAGER', 'HR_ADMIN')")
    @Operation(summary = "Get payroll variance alerts and simulation history")
    public ResponseEntity<ApiResponse<IntelligenceDto.PayrollIntelligenceOverview>> payrollOverview() {
        return ResponseEntity.ok(ApiResponse.ok(payrollIntelligenceService.getOverview()));
    }

    @PostMapping("/payroll/simulate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'FINANCE_ADMIN', 'FINANCE_MANAGER')")
    @Operation(summary = "Run what-if compensation simulation before payroll approval")
    public ResponseEntity<ApiResponse<IntelligenceDto.PayrollSimulationResponse>> simulatePayroll(
            @Valid @RequestBody IntelligenceDto.SimulatePayrollRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Payroll simulation completed.",
                        payrollIntelligenceService.simulatePayroll(request, principal)));
    }

    @PostMapping("/payroll/alerts/{alertId}/acknowledge")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'FINANCE_ADMIN', 'FINANCE_MANAGER')")
    @Operation(summary = "Acknowledge a payroll variance alert after Finance review")
    public ResponseEntity<ApiResponse<IntelligenceDto.VarianceAlertDto>> acknowledgeVarianceAlert(
            @PathVariable String alertId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Variance alert acknowledged.",
                payrollIntelligenceService.acknowledgeAlert(alertId, principal)));
    }

    // ---------------- Asset Lifecycle Intelligence ----------------

    @GetMapping("/assets/overview")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'IT_ADMIN', 'IT_SUPPORT', 'FINANCE_ADMIN', 'HR_ADMIN')")
    @Operation(summary = "Get asset book value depreciation, warranty alerts, repair TCO, and exit recovery metrics")
    public ResponseEntity<ApiResponse<IntelligenceDto.AssetIntelligenceOverview>> assetOverview() {
        return ResponseEntity.ok(ApiResponse.ok(assetIntelligenceService.getOverview()));
    }

    @PostMapping("/assets/{assetId}/depreciation")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'IT_ADMIN', 'FINANCE_ADMIN')")
    @Operation(summary = "Recalculate asset straight-line depreciation and book value")
    public ResponseEntity<ApiResponse<IntelligenceDto.AssetHealthItem>> recalculateDepreciation(
            @PathVariable String assetId,
            @RequestBody IntelligenceDto.UpdateDepreciationPolicyRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Asset depreciation recalculated.",
                assetIntelligenceService.recalculateAssetDepreciation(
                        assetId, request.getUsefulLifeMonths(), request.getSalvageValue())));
    }

    // ---------------- Workforce Skills Intelligence ----------------

    @GetMapping("/skills/catalog")
    @Operation(summary = "List organization skills catalog")
    public ResponseEntity<ApiResponse<List<SkillCatalog>>> skillsCatalog() {
        return ResponseEntity.ok(ApiResponse.ok(workforceIntelligenceService.listSkillsCatalog()));
    }

    @GetMapping("/skills/overview")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER', 'IT_ADMIN', 'FINANCE_ADMIN', 'EMPLOYEE')")
    @Operation(summary = "Get department skill matrix and explainable internal opportunity recommendations")
    public ResponseEntity<ApiResponse<IntelligenceDto.WorkforceSkillsOverview>> skillsOverview(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(workforceIntelligenceService.getOverview(principal)));
    }

    @GetMapping("/skills/employees/{employeeId}")
    @Operation(summary = "List skills mapped to an employee")
    public ResponseEntity<ApiResponse<List<IntelligenceDto.EmployeeSkillItem>>> getEmployeeSkills(
            @PathVariable String employeeId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(workforceIntelligenceService.getEmployeeSkills(employeeId, principal)));
    }

    @PostMapping("/skills/employees")
    @Operation(summary = "Create or update an employee skill proficiency record")
    public ResponseEntity<ApiResponse<IntelligenceDto.EmployeeSkillItem>> upsertEmployeeSkill(
            @Valid @RequestBody IntelligenceDto.UpsertEmployeeSkillRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Employee skill saved.",
                        workforceIntelligenceService.upsertEmployeeSkill(request, principal)));
    }

    @GetMapping("/skills/employees/{employeeId}/certifications")
    @Operation(summary = "List certifications held by an employee")
    public ResponseEntity<ApiResponse<List<EmployeeCertification>>> listCertifications(
            @PathVariable String employeeId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(workforceIntelligenceService.listCertifications(employeeId, principal)));
    }

    @PostMapping("/skills/certifications")
    @Operation(summary = "Add an employee certification record")
    public ResponseEntity<ApiResponse<EmployeeCertification>> addCertification(
            @Valid @RequestBody IntelligenceDto.AddCertificationRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Certification recorded.",
                        workforceIntelligenceService.addCertification(request, principal)));
    }

    @GetMapping("/skills/employees/{employeeId}/recommendations")
    @Operation(summary = "Generate explainable skill-gap and learning path recommendations for an employee")
    public ResponseEntity<ApiResponse<List<IntelligenceDto.OpportunityMatchRecommendation>>> recommendOpportunities(
            @PathVariable String employeeId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                workforceIntelligenceService.recommendOpportunitiesForEmployee(employeeId, principal)));
    }
}
