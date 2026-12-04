package com.company.hcm.employee.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "employee_exits")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeExit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, length = 36)
    private String employeeId;

    @Column(nullable = false, length = 40)
    private String exitType; // RESIGNATION, TERMINATION, RETIREMENT, CONTRACT_END

    @Column(nullable = false)
    private LocalDate resignationDate;

    @Column(nullable = false)
    private LocalDate lastWorkingDay;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "INITIATED"; // INITIATED, AWAITING_ASSET_CLEARANCE, COMPLETED, CANCELLED

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String assetClearanceStatus = "PENDING"; // PENDING, BLOCKED, CLEARED, EXCEPTION_APPROVED

    @Column(length = 500)
    private String clearanceExceptionReason;

    @Column(nullable = false, length = 150)
    private String initiatedBy;

    @Column(length = 150)
    private String approvedBy;

    private LocalDateTime approvedAt;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void onPrePersist() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now();
    }
}
