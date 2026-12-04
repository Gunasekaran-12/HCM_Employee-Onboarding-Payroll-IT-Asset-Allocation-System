package com.company.hcm.assets.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "assets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Asset {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, unique = true, length = 50)
    private String assetTag;

    @Column(nullable = false, unique = true, length = 100)
    private String serialNumber;

    @Column(nullable = false, length = 150)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private AssetCategory category;

    @Column(length = 100)
    private String manufacturer;

    @Column(nullable = false, length = 120)
    private String model;

    @Column(length = 1000)
    private String specifications;

    @Column(length = 120)
    private String location;

    private LocalDate purchaseDate;
    private LocalDate warrantyExpiry;

    @Column(precision = 19, scale = 2)
    private BigDecimal purchaseCost;

    @Column(name = "asset_condition", nullable = false, length = 30)
    private String condition; // NEW, EXCELLENT, GOOD, FAIR, DAMAGED

    @Column(nullable = false, length = 30)
    private String status; // AVAILABLE, ALLOCATED, UNDER_MAINTENANCE, DAMAGED, RETIRED

    private String allocatedEmployeeId;
    private LocalDate allocatedDate;
    private LocalDate expectedReturnDate;

    @Version
    @Column(nullable = false)
    @Builder.Default
    private Long version = 0L;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void onPrePersist() {
        LocalDateTime now = LocalDateTime.now();
        if (this.createdAt == null) this.createdAt = now;
        if (this.updatedAt == null) this.updatedAt = now;
    }

    @PreUpdate
    public void onPreUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
