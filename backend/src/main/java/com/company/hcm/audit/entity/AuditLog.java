package com.company.hcm.audit.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, length = 80)
    private String action;

    private String actorId;

    @Column(nullable = false, length = 150)
    private String actorName;

    @Column(length = 50)
    private String actorRole;

    @Column(nullable = false, length = 60)
    private String entityType;

    private String entityId;

    @Column(length = 1000)
    private String details;

    @Column(length = 64)
    private String ipAddress;

    @Column(length = 64)
    private String correlationId;

    @Column(length = 1000)
    private String previousValue;

    @Column(length = 1000)
    private String newValue;

    @Column(length = 500)
    private String reason;

    @Column(name = "checksum_sha256", length = 64)
    private String checksumSha256;

    @Column(name = "prev_checksum_sha256", length = 64)
    private String prevChecksumSha256;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void onPrePersist() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}
