package com.company.hcm.integration.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "domain_events_outbox")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DomainEventOutbox {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, length = 80)
    private String eventType;

    @Column(nullable = false, length = 60)
    private String aggregateType;

    @Column(nullable = false, length = 36)
    private String aggregateId;

    @Column(nullable = false, unique = true, length = 120)
    private String idempotencyKey;

    @Column(length = 64)
    private String correlationId;

    @Column(nullable = false, length = 4000)
    private String payloadJson;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "PENDING"; // PENDING, RETRY, PROCESSED, FAILED

    @Column(nullable = false)
    @Builder.Default
    private int retryCount = 0;

    @Column(nullable = false)
    @Builder.Default
    private int maxRetries = 3;

    @Column(nullable = false)
    private LocalDateTime nextAttemptAt;

    @Column(length = 1000)
    private String lastError;

    private LocalDateTime processedAt;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void onPrePersist() {
        LocalDateTime now = LocalDateTime.now();
        if (this.createdAt == null) this.createdAt = now;
        if (this.nextAttemptAt == null) this.nextAttemptAt = now;
    }
}
