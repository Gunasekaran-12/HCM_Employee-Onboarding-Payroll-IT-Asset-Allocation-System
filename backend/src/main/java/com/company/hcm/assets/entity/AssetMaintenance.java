package com.company.hcm.assets.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "asset_maintenance")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssetMaintenance {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "asset_id", nullable = false)
    private String assetId;

    @Column(nullable = false, length = 500)
    private String issueDescription;

    @Column(length = 120)
    private String vendorName;

    @Column(precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal maintenanceCost = BigDecimal.ZERO;

    @Column(nullable = false)
    private LocalDate startedAt;

    private LocalDate completedAt;

    @Column(nullable = false, length = 30)
    private String status; // IN_PROGRESS, COMPLETED

    @Column(nullable = false, length = 150)
    private String recordedBy;

    @Column(length = 500)
    private String notes;
}
