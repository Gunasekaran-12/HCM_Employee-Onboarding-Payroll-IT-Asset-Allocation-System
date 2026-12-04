package com.company.hcm.integration.service;

import com.company.hcm.common.exception.ResourceNotFoundException;
import com.company.hcm.integration.entity.DomainEventOutbox;
import com.company.hcm.integration.repository.DomainEventOutboxRepository;
import com.company.hcm.notifications.service.NotificationService;
import com.company.hcm.security.filter.RequestCorrelationFilter;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class DomainEventService {

    private final DomainEventOutboxRepository outboxRepository;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @Transactional
    public DomainEventOutbox publishEvent(
            String eventType,
            String aggregateType,
            String aggregateId,
            String idempotencyKey,
            Object payload
    ) {
        Optional<DomainEventOutbox> existing = outboxRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return existing.get();
        }

        String json = serializePayload(payload);
        DomainEventOutbox event = DomainEventOutbox.builder()
                .eventType(eventType)
                .aggregateType(aggregateType)
                .aggregateId(aggregateId)
                .idempotencyKey(idempotencyKey)
                .correlationId(MDC.get(RequestCorrelationFilter.MDC_KEY))
                .payloadJson(json)
                .status("PENDING")
                .retryCount(0)
                .maxRetries(3)
                .nextAttemptAt(LocalDateTime.now())
                .build();

        return outboxRepository.save(event);
    }

    @Scheduled(fixedDelay = 20000)
    @Transactional
    public int processPendingEvents() {
        List<DomainEventOutbox> pending = outboxRepository
                .findTop50ByStatusInAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                        List.of("PENDING", "RETRY"), LocalDateTime.now());
        int processedCount = 0;
        for (DomainEventOutbox event : pending) {
            if (dispatchSingleEvent(event)) {
                processedCount++;
            }
        }
        return processedCount;
    }

    @Transactional
    public DomainEventOutbox retryEvent(String eventId) {
        DomainEventOutbox event = outboxRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Outbox event not found: " + eventId));
        if (!"PROCESSED".equals(event.getStatus())) {
            event.setStatus("PENDING");
            event.setNextAttemptAt(LocalDateTime.now());
            event.setLastError(null);
            if (event.getRetryCount() >= event.getMaxRetries()) {
                event.setMaxRetries(event.getRetryCount() + 2);
            }
            outboxRepository.save(event);
            dispatchSingleEvent(event);
        }
        return event;
    }

    private boolean dispatchSingleEvent(DomainEventOutbox event) {
        try {
            Map<String, Object> data = objectMapper.readValue(
                    event.getPayloadJson(), new TypeReference<>() {});
            if (Boolean.TRUE.equals(data.get("simulateFailure"))) {
                throw new IllegalStateException("Simulated downstream delivery failure for retry verification");
            }

            String summary = String.valueOf(data.getOrDefault("summary",
                    event.getEventType() + " processed for " + event.getAggregateType() + " " + event.getAggregateId()));
            String link = String.valueOf(data.getOrDefault("link", "/compliance"));
            String targetUserId = data.get("targetUserId") != null ? String.valueOf(data.get("targetUserId")) : null;

            String notificationType = switch (event.getEventType()) {
                case "PAYROLL_VARIANCE_DETECTED", "ASSET_WARRANTY_EXPIRING", "TASK_BLOCKED" -> "WARNING";
                case "EMPLOYEE_EXIT_INITIATED", "ASSET_RECOVERY_REQUIRED" -> "ALERT";
                default -> "INFO";
            };

            if (targetUserId != null && !targetUserId.isBlank()) {
                notificationService.notifyUser(targetUserId, event.getEventType(), summary, notificationType, link);
            } else {
                notificationService.broadcast(event.getEventType(), summary, notificationType, link);
            }

            event.setStatus("PROCESSED");
            event.setProcessedAt(LocalDateTime.now());
            event.setLastError(null);
            outboxRepository.save(event);
            return true;
        } catch (Exception ex) {
            int nextRetries = event.getRetryCount() + 1;
            event.setRetryCount(nextRetries);
            event.setLastError(truncate(ex.getMessage(), 1000));
            if (nextRetries >= event.getMaxRetries()) {
                event.setStatus("FAILED");
            } else {
                event.setStatus("RETRY");
                event.setNextAttemptAt(LocalDateTime.now().plusSeconds(30L * nextRetries));
            }
            outboxRepository.save(event);
            log.warn("Outbox delivery failed for event {} ({}): {}", event.getId(), event.getEventType(), ex.getMessage());
            return false;
        }
    }

    @Transactional(readOnly = true)
    public Page<DomainEventOutbox> listEvents(String status, Pageable pageable) {
        if (status != null && !status.isBlank()) {
            return outboxRepository.findByStatusOrderByCreatedAtDesc(status.trim().toUpperCase(), pageable);
        }
        return outboxRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    @Transactional(readOnly = true)
    public long countByStatus(String status) {
        return outboxRepository.countByStatus(status);
    }

    private String serializePayload(Object payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            return truncate(json, 4000);
        } catch (Exception e) {
            return "{\"raw\":\"" + truncate(String.valueOf(payload), 3900).replace("\"", "'") + "\"}";
        }
    }

    private String truncate(String val, int max) {
        if (val == null) return null;
        return val.length() <= max ? val : val.substring(0, max);
    }
}
