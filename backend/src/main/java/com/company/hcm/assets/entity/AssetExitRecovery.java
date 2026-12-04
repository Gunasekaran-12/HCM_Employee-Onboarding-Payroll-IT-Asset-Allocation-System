package com.company.hcm.assets.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "asset_exit_recoveries")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssetExitRecovery {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, length = 36)
    private String exitId;

    @Column(nullable = false, length = 36)
    private String employeeId;

    @Column(nullable = false, length = 36)
    private String assetId;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String recoveryStatus = "PENDING_RETURN"; // PENDING_RETURN, RETURNED, LOST, DAMAGED, WRITTEN_OFF

    @Column(length = 500)
    private String conditionNotes;

    @Column(length = 150)
    private String verifiedBy;

    private LocalDateTime verifiedAt;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void onPrePersist() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now();
    }
}
