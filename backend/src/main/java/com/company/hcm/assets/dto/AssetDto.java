package com.company.hcm.assets.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class AssetDto {

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateAssetRequest {
        @NotBlank(message = "Asset tag is required")
        private String assetTag;

        @NotBlank(message = "Serial number is required")
        private String serialNumber;

        @NotBlank(message = "Asset name is required")
        private String name;

        @NotBlank(message = "Asset category/type is required")
        private String type;

        private String manufacturer;

        @NotBlank(message = "Model is required")
        private String model;

        private String specifications;
        private String location;
        private String condition;
        private LocalDate purchaseDate;
        private LocalDate warrantyExpiry;

        @DecimalMin(value = "0.00", message = "Purchase cost cannot be negative")
        private BigDecimal purchaseCost;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AllocateAssetRequest {
        private String assetId;

        @NotBlank(message = "Target employee ID is required")
        private String employeeId;

        private LocalDate expectedReturnDate;
        private String notes;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReturnAssetRequest {
        @NotBlank(message = "Return condition is required")
        private String condition;

        private String notes;
        private Boolean sendToMaintenance;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MaintenanceRequest {
        @NotBlank(message = "Issue description is required")
        private String issueDescription;

        private String vendorName;

        @DecimalMin(value = "0.00", message = "Maintenance cost cannot be negative")
        private BigDecimal maintenanceCost;

        private String notes;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CompleteMaintenanceRequest {
        private String resolvedCondition;
        private BigDecimal maintenanceCost;
        private String notes;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AssetAllocationHistoryDto {
        private String id;
        private String employeeId;
        private String employeeName;
        private LocalDate allocatedDate;
        private LocalDate expectedReturnDate;
        private LocalDate returnedDate;
        private String allocatedBy;
        private String returnCondition;
        private String status;
        private String notes;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AssetResponse {
        private String id;
        private String assetTag;
        private String serialNumber;
        private String name;
        private String type;
        private String categoryName;
        private String manufacturer;
        private String model;
        private String specifications;
        private String location;
        private String condition;
        private String status;
        private String allocatedEmployeeId;
        private String allocatedEmployeeName;
        private LocalDate allocatedDate;
        private LocalDate expectedReturnDate;
        private LocalDate purchaseDate;
        private LocalDate warrantyExpiry;
        private BigDecimal purchaseCost;
        private LocalDateTime createdAt;
        private List<AssetAllocationHistoryDto> history;
    }
}
