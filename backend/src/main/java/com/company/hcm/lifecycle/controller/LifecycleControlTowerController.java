package com.company.hcm.lifecycle.controller;

import com.company.hcm.common.response.ApiResponse;
import com.company.hcm.lifecycle.dto.LifecycleDto;
import com.company.hcm.lifecycle.entity.LifecycleTaskDependency;
import com.company.hcm.lifecycle.service.LifecycleControlTowerService;
import com.company.hcm.onboarding.entity.OnboardingTask;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/lifecycle")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER', 'IT_ADMIN', 'IT_SUPPORT', 'FINANCE_ADMIN', 'FINANCE_MANAGER')")
@Tag(name = "Employee Lifecycle Control Tower", description = "Stage progression, readiness scores, task dependency blocking, and SLA alerts")
public class LifecycleControlTowerController {

    private final LifecycleControlTowerService controlTowerService;

    @GetMapping("/overview")
    @Operation(summary = "Get Lifecycle Control Tower overview across onboarding, SLA alerts, transfers, and exits")
    public ResponseEntity<ApiResponse<LifecycleDto.LifecycleOverviewResponse>> overview() {
        return ResponseEntity.ok(ApiResponse.ok(controlTowerService.getOverview()));
    }

    @GetMapping("/onboarding/{onboardingId}")
    @Operation(summary = "Inspect detailed pipeline readiness, dependencies, and bottlenecks for a candidate")
    public ResponseEntity<ApiResponse<LifecycleDto.OnboardingPipelineCard>> pipelineDetail(@PathVariable String onboardingId) {
        return ResponseEntity.ok(ApiResponse.ok(controlTowerService.getPipelineDetail(onboardingId)));
    }

    @PostMapping("/dependencies")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER')")
    @Operation(summary = "Add a prerequisite dependency between onboarding tasks")
    public ResponseEntity<ApiResponse<LifecycleTaskDependency>> addDependency(
            @Valid @RequestBody LifecycleDto.AddDependencyRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Task dependency created.", controlTowerService.addDependency(request)));
    }

    @PatchMapping("/tasks/{taskId}/block")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER', 'IT_ADMIN', 'FINANCE_ADMIN')")
    @Operation(summary = "Mark or clear an explicit task blocker with operational reason")
    public ResponseEntity<ApiResponse<OnboardingTask>> updateTaskBlock(
            @PathVariable String taskId,
            @RequestBody LifecycleDto.UpdateTaskBlockRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Task block status updated.",
                controlTowerService.updateTaskBlockStatus(taskId, request)));
    }

    @PostMapping("/recalculate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER')")
    @Operation(summary = "Recalculate stage readiness scores, SLA status, and dependency blocking across pipelines")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> recalculate() {
        int count = controlTowerService.recalculateAllPipelines();
        return ResponseEntity.ok(ApiResponse.ok("Lifecycle pipelines synchronized.", Map.of("syncedPipelines", count)));
    }
}
