package com.company.hcm.onboarding.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class OnboardingDto {

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class InitiateOnboardingRequest {
        @NotBlank(message = "Candidate name is required")
        private String candidateName;

        @NotBlank(message = "Candidate email is required")
        @Email(message = "Valid email address is required")
        private String email;

        @NotBlank(message = "Phone number is required")
        private String phone;

        @NotBlank(message = "Department is required")
        private String department;

        @NotBlank(message = "Designation is required")
        private String designation;

        private LocalDate expectedJoiningDate;
        private String notes;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateTaskRequest {
        @NotBlank(message = "Onboarding record ID is required")
        private String onboardingId;

        @NotBlank(message = "Task title is required")
        private String title;

        private String description;
        private String assignedDepartment;
        private String ownerRole;
        private LocalDate dueDate;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateTaskRequest {
        private Boolean isCompleted;
        private String status;
        private String notes;
        private String remarks;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApproveOnboardingRequest {
        private String notes;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OnboardingTaskResponse {
        private String id;
        private String onboardingId;
        private String title;
        private String description;
        private String assignedDepartment;
        private String assignedUserId;
        private String ownerRole;
        private LocalDate dueDate;
        private String status;
        @com.fasterxml.jackson.annotation.JsonProperty("isCompleted")
        private boolean isCompleted;
        private LocalDateTime completedAt;
        private String completedBy;
        private String remarks;
        private boolean required;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OnboardingRecordResponse {
        private String id;
        private String candidateName;
        private String email;
        private String phone;
        private String department;
        private String designation;
        private LocalDate expectedJoiningDate;
        private String status;
        private int progressPercent;
        private String notes;
        private String hrApprovalNotes;
        private String employeeId;
        private String approvedBy;
        private LocalDateTime approvedAt;
        private LocalDateTime createdAt;
        private List<OnboardingTaskResponse> tasks;
    }
}
