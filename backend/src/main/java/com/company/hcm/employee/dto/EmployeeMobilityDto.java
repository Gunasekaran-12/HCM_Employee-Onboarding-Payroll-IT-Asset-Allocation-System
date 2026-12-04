package com.company.hcm.employee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class EmployeeMobilityDto {

    private EmployeeMobilityDto() {}

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateTransferRequest {
        @NotBlank(message = "Change type is required (TRANSFER, PROMOTION, TRANSFER_AND_PROMOTION)")
        private String changeType;

        @NotBlank(message = "Target department is required")
        private String targetDepartment;

        @NotBlank(message = "Target designation is required")
        private String targetDesignation;

        private LocalDate effectiveDate;

        @NotBlank(message = "Reason is required")
        private String reason;

        private Boolean approveImmediately;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TransferResponse {
        private String id;
        private String employeeId;
        private String employeeCode;
        private String employeeName;
        private String changeType;
        private String fromDepartment;
        private String toDepartment;
        private String fromDesignation;
        private String toDesignation;
        private LocalDate effectiveDate;
        private String reason;
        private String status;
        private String requestedBy;
        private String approvedBy;
        private LocalDateTime approvedAt;
        private LocalDateTime createdAt;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InitiateExitRequest {
        @NotBlank(message = "Exit type is required (RESIGNATION, TERMINATION, RETIREMENT, CONTRACT_END)")
        private String exitType;

        private LocalDate resignationDate;

        @NotNull(message = "Last working day is required")
        private LocalDate lastWorkingDay;

        @NotBlank(message = "Exit reason is required")
        private String reason;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResolveAssetRecoveryRequest {
        @NotBlank(message = "Recovery status is required (RETURNED, LOST, DAMAGED, WRITTEN_OFF)")
        private String recoveryStatus;

        private String returnCondition;
        private String conditionNotes;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CompleteExitRequest {
        private String clearanceExceptionReason;
        private String notes;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AssetRecoveryItemResponse {
        private String id;
        private String assetId;
        private String assetTag;
        private String assetName;
        private String serialNumber;
        private String recoveryStatus;
        private String conditionNotes;
        private String verifiedBy;
        private LocalDateTime verifiedAt;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ExitResponse {
        private String id;
        private String employeeId;
        private String employeeCode;
        private String employeeName;
        private String exitType;
        private LocalDate resignationDate;
        private LocalDate lastWorkingDay;
        private String reason;
        private String status;
        private String assetClearanceStatus;
        private String clearanceExceptionReason;
        private String initiatedBy;
        private String approvedBy;
        private LocalDateTime approvedAt;
        private LocalDateTime createdAt;
        private List<AssetRecoveryItemResponse> assetRecoveries;
    }
}
