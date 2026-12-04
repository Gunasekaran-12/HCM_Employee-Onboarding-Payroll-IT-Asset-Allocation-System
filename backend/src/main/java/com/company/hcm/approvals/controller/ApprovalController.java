package com.company.hcm.approvals.controller;

import com.company.hcm.approvals.dto.ApprovalDto;
import com.company.hcm.approvals.entity.ApprovalHistory;
import com.company.hcm.approvals.service.ApprovalService;
import com.company.hcm.audit.entity.AuditLog;
import com.company.hcm.audit.service.AuditService;
import com.company.hcm.common.response.ApiResponse;
import com.company.hcm.common.response.PagedResponse;
import com.company.hcm.security.principal.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/approvals")
@RequiredArgsConstructor
@Tag(name = "Approvals & Audit Trail", description = "Centralized workflow approvals and immutable audit log queries")
public class ApprovalController {

    private final ApprovalService approvalService;
    private final AuditService auditService;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER', 'FINANCE_ADMIN', 'FINANCE_MANAGER', 'IT_ADMIN')")
    @Operation(summary = "List approval requests optionally filtered by status")
    public ResponseEntity<ApiResponse<PagedResponse<ApprovalDto.ApprovalResponse>>> getAll(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(approvalService.listAll(status, PageRequest.of(page, size))));
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER', 'FINANCE_ADMIN', 'FINANCE_MANAGER', 'IT_ADMIN')")
    @Operation(summary = "List pending approval requests optionally filtered by category")
    public ResponseEntity<ApiResponse<PagedResponse<ApprovalDto.ApprovalResponse>>> getPending(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String category
    ) {
        return ResponseEntity.ok(ApiResponse.ok(approvalService.listPending(category, PageRequest.of(page, size))));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER', 'FINANCE_ADMIN', 'FINANCE_MANAGER', 'IT_ADMIN', 'IT_SUPPORT')")
    @Operation(summary = "Submit a new approval request")
    public ResponseEntity<ApiResponse<ApprovalDto.ApprovalResponse>> submit(
            @Valid @RequestBody ApprovalDto.CreateApprovalRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Approval request submitted.", approvalService.createRequest(request, principal)));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER', 'FINANCE_ADMIN', 'FINANCE_MANAGER', 'IT_ADMIN')")
    @Operation(summary = "Approve a pending approval request")
    public ResponseEntity<ApiResponse<ApprovalDto.ApprovalResponse>> approve(
            @PathVariable String id,
            @RequestBody(required = false) ApprovalDto.DecisionRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        String remarks = request != null ? (request.getRemarks() != null ? request.getRemarks() : request.getReason()) : null;
        return ResponseEntity.ok(ApiResponse.ok("Request approved.",
                approvalService.decide(id, "APPROVE", remarks, principal)));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER', 'FINANCE_ADMIN', 'FINANCE_MANAGER', 'IT_ADMIN')")
    @Operation(summary = "Reject a pending approval request")
    public ResponseEntity<ApiResponse<ApprovalDto.ApprovalResponse>> reject(
            @PathVariable String id,
            @RequestBody(required = false) ApprovalDto.DecisionRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        String remarks = request != null ? (request.getRemarks() != null ? request.getRemarks() : request.getReason()) : null;
        return ResponseEntity.ok(ApiResponse.ok("Request rejected.",
                approvalService.decide(id, "REJECT", remarks, principal)));
    }

    @PostMapping("/{id}/action")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER', 'FINANCE_ADMIN', 'FINANCE_MANAGER', 'IT_ADMIN')")
    @Operation(summary = "Process approval or rejection decision")
    public ResponseEntity<ApiResponse<ApprovalDto.ApprovalResponse>> act(
            @PathVariable String id,
            @RequestBody ApprovalDto.DecisionRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        String remarks = request.getRemarks() != null ? request.getRemarks() : request.getReason();
        return ResponseEntity.ok(ApiResponse.ok("Approval decision recorded.",
                approvalService.decide(id, request.getAction(), remarks, principal)));
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER', 'FINANCE_ADMIN', 'FINANCE_MANAGER', 'IT_ADMIN')")
    @Operation(summary = "View approval decision history")
    public ResponseEntity<ApiResponse<List<ApprovalHistory>>> approvalHistory(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(approvalService.getHistory(id)));
    }

    @GetMapping("/audit-trail")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER', 'FINANCE_ADMIN', 'FINANCE_MANAGER', 'IT_ADMIN')")
    @Operation(summary = "Query immutable enterprise audit trail")
    public ResponseEntity<ApiResponse<PagedResponse<AuditLog>>> getAuditTrail(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String entityId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(PagedResponse.from(
                auditService.findAuditTrail(entityType, entityId, PageRequest.of(page, size))
        )));
    }
}
