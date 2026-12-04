package com.company.hcm.onboarding.controller;

import com.company.hcm.common.response.ApiResponse;
import com.company.hcm.common.response.PagedResponse;
import com.company.hcm.onboarding.dto.OnboardingDto;
import com.company.hcm.onboarding.service.OnboardingService;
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
@RequestMapping("/api/v1/onboarding")
@RequiredArgsConstructor
@Tag(name = "Onboarding Workflow", description = "Candidate onboarding checklists, departmental task assignments, and HR sign-off")
public class OnboardingController {

    private final OnboardingService onboardingService;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER', 'IT_ADMIN', 'IT_SUPPORT', 'FINANCE_ADMIN', 'FINANCE_MANAGER')")
    @Operation(summary = "List onboarding workflows")
    public ResponseEntity<ApiResponse<PagedResponse<OnboardingDto.OnboardingRecordResponse>>> getAll(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(onboardingService.listRecords(
                status, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        )));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER', 'IT_ADMIN', 'IT_SUPPORT', 'FINANCE_ADMIN', 'FINANCE_MANAGER')")
    @Operation(summary = "Get onboarding record with all tasks")
    public ResponseEntity<ApiResponse<OnboardingDto.OnboardingRecordResponse>> getById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(onboardingService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER')")
    @Operation(summary = "Initiate onboarding workflow for a new candidate")
    public ResponseEntity<ApiResponse<OnboardingDto.OnboardingRecordResponse>> initiate(
            @Valid @RequestBody OnboardingDto.InitiateOnboardingRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        OnboardingDto.OnboardingRecordResponse created = onboardingService.initiate(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Onboarding workflow initiated.", created));
    }

    @GetMapping("/tasks")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER', 'IT_ADMIN', 'IT_SUPPORT', 'FINANCE_ADMIN')")
    @Operation(summary = "List onboarding tasks optionally filtered by onboardingId")
    public ResponseEntity<ApiResponse<List<OnboardingDto.OnboardingTaskResponse>>> listTasks(
            @RequestParam(required = false) String onboardingId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(onboardingService.listAllTasks(onboardingId)));
    }

    @PostMapping("/tasks")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER')")
    @Operation(summary = "Add a custom onboarding task")
    public ResponseEntity<ApiResponse<OnboardingDto.OnboardingTaskResponse>> createTask(
            @Valid @RequestBody OnboardingDto.CreateTaskRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        OnboardingDto.OnboardingTaskResponse created = onboardingService.addTask(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Onboarding task created.", created));
    }

    @PatchMapping("/tasks/{taskId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER', 'IT_ADMIN', 'IT_SUPPORT', 'FINANCE_ADMIN')")
    @Operation(summary = "Update completion state of an onboarding task")
    public ResponseEntity<ApiResponse<OnboardingDto.OnboardingTaskResponse>> updateTask(
            @PathVariable String taskId,
            @RequestBody OnboardingDto.UpdateTaskRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Onboarding task updated.",
                onboardingService.updateTask(taskId, request, principal)));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER')")
    @Operation(summary = "Approve onboarding completion and activate employee profile")
    public ResponseEntity<ApiResponse<OnboardingDto.OnboardingRecordResponse>> approve(
            @PathVariable String id,
            @RequestBody(required = false) OnboardingDto.ApproveOnboardingRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Onboarding approved and employee profile activated.",
                onboardingService.approveOnboarding(id, request, principal)));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER')")
    @Operation(summary = "Reject an onboarding record")
    public ResponseEntity<ApiResponse<OnboardingDto.OnboardingRecordResponse>> reject(
            @PathVariable String id,
            @RequestBody(required = false) OnboardingDto.ApproveOnboardingRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Onboarding rejected.",
                onboardingService.rejectOnboarding(id, request, principal)));
    }
}
