package com.company.hcm.intelligence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payroll_variance_alerts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayrollVarianceAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, length = 36)
    private String employeeId;

    @Column(length = 36)
    private String payrollRunId;

    @Column(nullable = false, length = 7)
    private String period;

    @Column(nullable = false, length = 50)
    private String alertType; // SALARY_SPIKE, UNUSUAL_DEDUCTION, NET_VARIANCE, MANUAL_OVERRIDE

    @Column(nullable = false, length = 20)
    private String severity; // INFO, WARNING, CRITICAL

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal previousAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal newAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 7, scale = 2)
    @Builder.Default
    private BigDecimal variancePercent = BigDecimal.ZERO;

    @Column(nullable = false, length = 1000)
    private String explanation;

    @Column(length = 150)
    private String modifiedBy;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String approvalStatus = "PENDING_FINANCE_REVIEW"; // PENDING_FINANCE_REVIEW, ACKNOWLEDGED, ESCALATED

    @Column(nullable = false)
    @Builder.Default
    private boolean acknowledged = false;

    @Column(length = 150)
    private String acknowledgedBy;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void onPrePersist() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now();
    }
}
