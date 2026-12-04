package com.company.hcm.intelligence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payroll_simulations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayrollSimulation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, length = 36)
    private String employeeId;

    @Column(length = 7)
    private String basePeriod;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal proposedBasic;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal proposedHra;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal proposedAllowances;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal proposedBonus = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal proposedPf;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal proposedPt;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal proposedTds;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal currentGross;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal simulatedGross;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal currentNet;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal simulatedNet;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal deltaNet;

    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal variancePercent;

    @Column(nullable = false, length = 1000)
    private String explanation;

    @Column(nullable = false, length = 150)
    private String simulatedBy;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void onPrePersist() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now();
    }
}
