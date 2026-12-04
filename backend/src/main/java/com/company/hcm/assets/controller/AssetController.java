package com.company.hcm.assets.controller;

import com.company.hcm.assets.dto.AssetDto;
import com.company.hcm.assets.entity.AssetCategory;
import com.company.hcm.assets.entity.AssetMaintenance;
import com.company.hcm.assets.service.AssetService;
import com.company.hcm.common.exception.BusinessException;
import com.company.hcm.common.response.ApiResponse;
import com.company.hcm.common.response.PagedResponse;
import com.company.hcm.security.principal.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/assets")
@RequiredArgsConstructor
@Tag(name = "IT Asset Management", description = "IT hardware inventory, lock-protected allocation, returns, and maintenance history")
public class AssetController {

    private final AssetService assetService;

    @GetMapping("/categories")
    @Operation(summary = "List IT asset categories")
    public ResponseEntity<ApiResponse<List<AssetCategory>>> categories() {
        return ResponseEntity.ok(ApiResponse.ok(assetService.listCategories()));
    }

    @GetMapping
    @Operation(summary = "List assets (IT/Admin see all; Employees see assigned hardware)")
    public ResponseEntity<ApiResponse<PagedResponse<AssetDto.AssetResponse>>> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(assetService.listAssets(
                search, type, status,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")),
                principal
        )));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get asset details and allocation history")
    public ResponseEntity<ApiResponse<AssetDto.AssetResponse>> getById(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(assetService.getAssetById(id, principal)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'IT_ADMIN', 'IT_SUPPORT')")
    @Operation(summary = "Register a new IT asset")
    public ResponseEntity<ApiResponse<AssetDto.AssetResponse>> create(
            @Valid @RequestBody AssetDto.CreateAssetRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        AssetDto.AssetResponse created = assetService.createAsset(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Asset registered successfully.", created));
    }

    @PostMapping("/allocate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'IT_ADMIN', 'IT_SUPPORT')")
    @Operation(summary = "Allocate an available asset to an employee")
    public ResponseEntity<ApiResponse<AssetDto.AssetResponse>> allocateByBody(
            @Valid @RequestBody AssetDto.AllocateAssetRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        if (request.getAssetId() == null || request.getAssetId().isBlank()) {
            throw new BusinessException("assetId is required.");
        }
        return ResponseEntity.ok(ApiResponse.ok("Asset allocated successfully.",
                assetService.allocateAsset(request.getAssetId(), request, principal)));
    }

    @PostMapping("/{id}/allocate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'IT_ADMIN', 'IT_SUPPORT')")
    @Operation(summary = "Allocate an available asset to an employee by asset path ID")
    public ResponseEntity<ApiResponse<AssetDto.AssetResponse>> allocateByPath(
            @PathVariable String id,
            @Valid @RequestBody AssetDto.AllocateAssetRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Asset allocated successfully.",
                assetService.allocateAsset(id, request, principal)));
    }

    @PostMapping("/{id}/return")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'IT_ADMIN', 'IT_SUPPORT')")
    @Operation(summary = "Return an allocated asset with condition assessment")
    public ResponseEntity<ApiResponse<AssetDto.AssetResponse>> returnAsset(
            @PathVariable String id,
            @Valid @RequestBody AssetDto.ReturnAssetRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Asset returned successfully.",
                assetService.returnAsset(id, request, principal)));
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'IT_ADMIN', 'IT_SUPPORT')")
    @Operation(summary = "Retrieve asset allocation & return history")
    public ResponseEntity<ApiResponse<List<AssetDto.AssetAllocationHistoryDto>>> history(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(assetService.getAllocationHistory(id)));
    }

    @GetMapping("/{id}/maintenance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'IT_ADMIN', 'IT_SUPPORT')")
    @Operation(summary = "List asset maintenance records")
    public ResponseEntity<ApiResponse<List<AssetMaintenance>>> maintenanceHistory(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(assetService.getMaintenanceHistory(id)));
    }

    @PostMapping("/{id}/maintenance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'IT_ADMIN', 'IT_SUPPORT')")
    @Operation(summary = "Log a new maintenance / repair ticket for an asset")
    public ResponseEntity<ApiResponse<AssetMaintenance>> logMaintenance(
            @PathVariable String id,
            @Valid @RequestBody AssetDto.MaintenanceRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Maintenance ticket opened.", assetService.recordMaintenance(id, request, principal)));
    }

    @PatchMapping("/maintenance/{maintenanceId}/complete")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'IT_ADMIN', 'IT_SUPPORT')")
    @Operation(summary = "Complete an asset maintenance ticket and restore availability")
    public ResponseEntity<ApiResponse<AssetMaintenance>> completeMaintenance(
            @PathVariable String maintenanceId,
            @RequestBody(required = false) AssetDto.CompleteMaintenanceRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Maintenance completed.",
                assetService.completeMaintenance(maintenanceId, request, principal)));
    }
}
