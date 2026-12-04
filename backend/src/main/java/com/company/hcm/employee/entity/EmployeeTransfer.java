package com.company.hcm.employee.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "employee_transfers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeTransfer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, length = 36)
    private String employeeId;

    @Column(nullable = false, length = 40)
    private String changeType; // TRANSFER, PROMOTION, TRANSFER_AND_PROMOTION

    @Column(nullable = false, length = 36)
    private String fromDepartmentId;

    @Column(nullable = false, length = 36)
    private String toDepartmentId;

    @Column(nullable = false, length = 36)
    private String fromDesignationId;

    @Column(nullable = false, length = 36)
    private String toDesignationId;

    @Column(nullable = false)
    private LocalDate effectiveDate;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "PENDING"; // PENDING, APPROVED, COMPLETED, REJECTED

    @Column(nullable = false, length = 150)
    private String requestedBy;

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
