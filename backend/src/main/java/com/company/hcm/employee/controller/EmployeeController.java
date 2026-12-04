package com.company.hcm.employee.controller;

import com.company.hcm.common.response.ApiResponse;
import com.company.hcm.common.response.PagedResponse;
import com.company.hcm.employee.dto.EmployeeDto;
import com.company.hcm.employee.dto.EmployeeMobilityDto;
import com.company.hcm.employee.entity.EmployeeHistory;
import com.company.hcm.employee.service.EmployeeMobilityService;
import com.company.hcm.employee.service.EmployeeService;
import com.company.hcm.security.principal.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/employees")
@RequiredArgsConstructor
@Tag(name = "Employee Management", description = "Employee directory, lifecycle transitions, history, and document verification")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final EmployeeMobilityService mobilityService;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER', 'FINANCE_ADMIN', 'FINANCE_MANAGER', 'IT_ADMIN', 'IT_SUPPORT')")
    @Operation(summary = "Search and paginate employees with department, designation, and status filters")
    public ResponseEntity<ApiResponse<PagedResponse<EmployeeDto.EmployeeResponse>>> getAllEmployees(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String designation,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sort,
            @RequestParam(defaultValue = "desc") String direction
    ) {
        Sort sortOrder = "asc".equalsIgnoreCase(direction) ? Sort.by(sort).ascending() : Sort.by(sort).descending();
        PagedResponse<EmployeeDto.EmployeeResponse> result = employeeService.searchEmployees(
                search, department, designation, status, PageRequest.of(page, size, sortOrder)
        );
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get employee details (HR/Finance/Admin/IT_ADMIN or self)")
    public ResponseEntity<ApiResponse<EmployeeDto.EmployeeResponse>> getById(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(employeeService.getEmployeeById(id, principal)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER')")
    @Operation(summary = "Create a new employee record")
    public ResponseEntity<ApiResponse<EmployeeDto.EmployeeResponse>> create(
            @Valid @RequestBody EmployeeDto.CreateEmployeeRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        EmployeeDto.EmployeeResponse created = employeeService.createEmployee(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Employee created successfully.", created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER')")
    @Operation(summary = "Update employee profile details")
    public ResponseEntity<ApiResponse<EmployeeDto.EmployeeResponse>> update(
            @PathVariable String id,
            @Valid @RequestBody EmployeeDto.UpdateEmployeeRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Employee updated.", employeeService.updateEmployee(id, request, principal)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER')")
    @Operation(summary = "Transition employee employment status")
    public ResponseEntity<ApiResponse<EmployeeDto.EmployeeResponse>> updateStatus(
            @PathVariable String id,
            @Valid @RequestBody EmployeeDto.UpdateStatusRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Employment status updated.", employeeService.updateStatus(id, request, principal)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    @Operation(summary = "Soft-terminate employee record")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        employeeService.deactivateOrDeleteEmployee(id, principal);
        return ResponseEntity.ok(ApiResponse.ok("Employee deactivated.", null));
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "Retrieve employee lifecycle change history")
    public ResponseEntity<ApiResponse<List<EmployeeHistory>>> history(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(employeeService.getHistory(id, principal)));
    }

    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload employee verification document (PDF/PNG/JPEG up to 5MB)")
    public ResponseEntity<ApiResponse<EmployeeDto.EmployeeDocumentResponse>> uploadDocument(
            @PathVariable String id,
            @RequestParam("documentType") String documentType,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        EmployeeDto.EmployeeDocumentResponse uploaded = employeeService.uploadDocument(id, documentType, file, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Document uploaded successfully.", uploaded));
    }

    @GetMapping("/{id}/documents")
    @Operation(summary = "List uploaded documents for an employee")
    public ResponseEntity<ApiResponse<List<EmployeeDto.EmployeeDocumentResponse>>> listDocuments(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(employeeService.listDocuments(id, principal)));
    }

    @PatchMapping("/documents/{documentId}/verify")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER')")
    @Operation(summary = "Verify or reject an employee document")
    public ResponseEntity<ApiResponse<EmployeeDto.EmployeeDocumentResponse>> verifyDocument(
            @PathVariable String documentId,
            @Valid @RequestBody EmployeeDto.VerifyDocumentRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Document verification updated.",
                employeeService.verifyDocument(documentId, request, principal)));
    }

    @GetMapping("/documents/{documentId}/download")
    @Operation(summary = "Download an employee document securely")
    public ResponseEntity<Resource> downloadDocument(
            @PathVariable String documentId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        EmployeeService.DocumentDownload download = employeeService.loadDocument(documentId, principal);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + download.fileName() + "\"")
                .body(download.resource());
    }

    @GetMapping("/{id}/transfers")
    @Operation(summary = "List department transfers and promotions for an employee")
    public ResponseEntity<ApiResponse<List<EmployeeMobilityDto.TransferResponse>>> listTransfers(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(mobilityService.listTransfersForEmployee(id, principal)));
    }

    @PostMapping("/{id}/transfers")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER')")
    @Operation(summary = "Initiate a department transfer or promotion workflow")
    public ResponseEntity<ApiResponse<EmployeeMobilityDto.TransferResponse>> createTransfer(
            @PathVariable String id,
            @Valid @RequestBody EmployeeMobilityDto.CreateTransferRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Employee mobility request recorded.",
                        mobilityService.initiateTransferOrPromotion(id, request, principal)));
    }

    @PostMapping("/transfers/{transferId}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER')")
    @Operation(summary = "Approve and execute a pending transfer or promotion")
    public ResponseEntity<ApiResponse<EmployeeMobilityDto.TransferResponse>> approveTransfer(
            @PathVariable String transferId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Transfer/promotion executed.",
                mobilityService.approveTransfer(transferId, principal)));
    }

    @GetMapping("/exits")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER', 'IT_ADMIN', 'IT_SUPPORT', 'FINANCE_ADMIN')")
    @Operation(summary = "List all employee exit and asset clearance records")
    public ResponseEntity<ApiResponse<List<EmployeeMobilityDto.ExitResponse>>> listAllExits() {
        return ResponseEntity.ok(ApiResponse.ok(mobilityService.listAllExits()));
    }

    @GetMapping("/{id}/exits")
    @Operation(summary = "List employee separation and asset clearance history")
    public ResponseEntity<ApiResponse<List<EmployeeMobilityDto.ExitResponse>>> listEmployeeExits(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(mobilityService.listExitsForEmployee(id, principal)));
    }

    @PostMapping("/{id}/exits")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER')")
    @Operation(summary = "Initiate employee exit with automatic IT asset recovery tracking")
    public ResponseEntity<ApiResponse<EmployeeMobilityDto.ExitResponse>> initiateExit(
            @PathVariable String id,
            @Valid @RequestBody EmployeeMobilityDto.InitiateExitRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Employee exit initiated with asset clearance verification.",
                        mobilityService.initiateExit(id, request, principal)));
    }

    @PatchMapping("/exits/{exitId}/recoveries/{assetId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'IT_ADMIN', 'IT_SUPPORT', 'HR_ADMIN')")
    @Operation(summary = "Resolve IT asset return/recovery condition for an exiting employee")
    public ResponseEntity<ApiResponse<EmployeeMobilityDto.ExitResponse>> resolveAssetRecovery(
            @PathVariable String exitId,
            @PathVariable String assetId,
            @Valid @RequestBody EmployeeMobilityDto.ResolveAssetRecoveryRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Asset recovery status updated.",
                mobilityService.resolveAssetRecovery(exitId, assetId, request, principal)));
    }

    @PostMapping("/exits/{exitId}/complete")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER')")
    @Operation(summary = "Complete employee exit (blocked if assets are unreturned unless authorized exception provided)")
    public ResponseEntity<ApiResponse<EmployeeMobilityDto.ExitResponse>> completeExit(
            @PathVariable String exitId,
            @RequestBody(required = false) EmployeeMobilityDto.CompleteExitRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Employee exit finalized.",
                mobilityService.completeExitClearance(exitId, request, principal)));
    }
}
