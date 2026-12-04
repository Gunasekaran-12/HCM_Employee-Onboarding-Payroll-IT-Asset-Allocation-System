package com.company.hcm.employee.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class EmployeeDto {

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateEmployeeRequest {
        @NotBlank(message = "First name is required")
        private String firstName;

        @NotBlank(message = "Last name is required")
        private String lastName;

        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email address")
        private String email;

        @NotBlank(message = "Phone number is required")
        private String phone;

        @NotBlank(message = "Department is required")
        private String department;

        @NotBlank(message = "Designation is required")
        private String designation;

        @NotNull(message = "Joining date is required")
        private LocalDate joiningDate;

        private String employmentType;
        private String status;
        private String reportingManagerId;

        @Pattern(regexp = "^$|^[A-Z]{5}[0-9]{4}[A-Z]{1}$", message = "Invalid PAN format")
        private String panNumber;

        private String aadhaarNumber;
        private String bankAccountNumber;
        private String bankIfsc;
        private String bankName;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UpdateEmployeeRequest {
        private String firstName;
        private String lastName;
        private String phone;
        private String department;
        private String designation;
        private LocalDate joiningDate;
        private String employmentType;
        private String status;
        private String reportingManagerId;
        private String panNumber;
        private String aadhaarNumber;
        private String bankAccountNumber;
        private String bankIfsc;
        private String bankName;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateStatusRequest {
        @NotBlank(message = "Target employment status is required")
        private String status;
        private String reason;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VerifyDocumentRequest {
        @NotBlank(message = "Verification status is required (VERIFIED or REJECTED)")
        private String verificationStatus;
        private String remarks;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EmployeeResponse {
        private String id;
        private String userId;
        private String employeeCode;
        private String firstName;
        private String lastName;
        private String email;
        private String phone;
        private String departmentId;
        private String department;
        private String designationId;
        private String designation;
        private LocalDate joiningDate;
        private String employmentType;
        private String status;
        private String reportingManagerId;
        private String reportingManagerName;
        private String panNumber;
        private String aadhaarNumber;
        private String bankAccountNumber;
        private String bankIfsc;
        private String bankName;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EmployeeDocumentResponse {
        private String id;
        private String employeeId;
        private String documentType;
        private String fileName;
        private String contentType;
        private long fileSize;
        private String verificationStatus;
        private String verifiedBy;
        private LocalDateTime verifiedAt;
        private String remarks;
        private LocalDateTime uploadedAt;
    }
}
