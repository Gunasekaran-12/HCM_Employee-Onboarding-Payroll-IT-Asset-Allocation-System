package com.company.hcm.approvals.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.time.LocalDateTime;

public class ApprovalDto {

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateApprovalRequest {
        @NotBlank(message = "Request type is required")
        private String requestType;

        @NotBlank(message = "Title is required")
        private String title;

        private String description;
        private String targetEntityType;
        private String targetEntityId;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DecisionRequest {
        private String action; // APPROVE, REJECT
        private String reason;
        private String remarks;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ApprovalResponse {
        private String id;
        private String category;
        private String requestType;
        private String title;
        private String description;
        private String requesterName;
        private String requesterRole;
        private LocalDateTime requestedAt;
        private String status;
        private String targetEntityType;
        private String targetEntityId;
        private String decisionBy;
        private LocalDateTime decisionAt;
        private String decisionReason;
    }
}
