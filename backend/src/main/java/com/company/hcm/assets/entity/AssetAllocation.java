package com.company.hcm.assets.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "asset_allocations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssetAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "asset_id", nullable = false)
    private String assetId;

    @Column(name = "employee_id", nullable = false)
    private String employeeId;

    private String allocatedByUserId;

    @Column(nullable = false)
    private LocalDate allocatedDate;

    private LocalDate expectedReturnDate;
    private LocalDate returnedDate;

    @Column(length = 30)
    private String returnCondition;

    @Column(nullable = false, length = 30)
    private String status; // ACTIVE, RETURNED

    @Column(length = 500)
    private String notes;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void onPrePersist() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now();
    }
}
