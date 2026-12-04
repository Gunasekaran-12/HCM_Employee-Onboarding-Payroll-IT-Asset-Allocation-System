package com.company.hcm.lifecycle.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class LifecycleDto {

    private LifecycleDto() {}

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AddDependencyRequest {
        @NotBlank(message = "Dependent taskId is required")
        private String taskId;

        @NotBlank(message = "Prerequisite dependsOnTaskId is required")
        private String dependsOnTaskId;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateTaskBlockRequest {
        private boolean blocked;
        private String blockingReason;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PipelineTaskStatus {
        private String taskId;
        private String title;
        private String assignedDepartment;
        private String ownerRole;
        private String status;
        private boolean completed;
        private LocalDate dueDate;
        private LocalDateTime slaDueAt;
        private boolean overdueSla;
        private boolean blocked;
        private String blockingReason;
        private List<String> dependsOnTaskIds;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OnboardingPipelineCard {
        private String onboardingId;
        private String candidateName;
        private String department;
        private String designation;
        private String status;
        private LocalDate expectedJoiningDate;
        private int progressPercent;
        private int readinessScore;
        private long totalTasks;
        private long completedTasks;
        private long overdueTasks;
        private long blockedTasks;
        private String primaryBlockingDepartment;
        private String blockingSummary;
        private List<PipelineTaskStatus> tasks;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DepartmentBlockerSummary {
        private String department;
        private long pendingTasks;
        private long blockedTasks;
        private long overdueTasks;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class LifecycleOverviewResponse {
        private int averageReadinessScore;
        private long activePipelines;
        private long overdueSlaCount;
        private long blockedTasksCount;
        private long pendingTransfersCount;
        private long blockedExitsCount;
        private List<DepartmentBlockerSummary> blockingDepartments;
        private List<OnboardingPipelineCard> pipelines;
    }
}
