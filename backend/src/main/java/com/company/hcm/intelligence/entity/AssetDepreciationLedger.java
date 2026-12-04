package com.company.hcm.intelligence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "asset_depreciation_ledger")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssetDepreciationLedger {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, unique = true, length = 36)
    private String assetId;

    @Column(nullable = false)
    @Builder.Default
    private int usefulLifeMonths = 36;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal salvageValue = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal purchaseCost = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal monthlyDepreciation = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal accumulatedDepreciation = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal currentBookValue = BigDecimal.ZERO;

    @Column(nullable = false)
    private LocalDateTime lastCalculatedAt;

    @PrePersist
    @PreUpdate
    public void onTouch() {
        if (this.lastCalculatedAt == null) this.lastCalculatedAt = LocalDateTime.now();
    }
}
