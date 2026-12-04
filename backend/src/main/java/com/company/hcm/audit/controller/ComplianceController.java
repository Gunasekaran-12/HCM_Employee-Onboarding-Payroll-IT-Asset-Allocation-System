package com.company.hcm.audit.controller;

import com.company.hcm.audit.dto.ComplianceDto;
import com.company.hcm.audit.entity.AuditLog;
import com.company.hcm.audit.service.AuditService;
import com.company.hcm.common.response.ApiResponse;
import com.company.hcm.common.response.PagedResponse;
import com.company.hcm.integration.entity.DomainEventOutbox;
import com.company.hcm.integration.service.DomainEventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/compliance")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'FINANCE_ADMIN', 'IT_ADMIN')")
@Tag(name = "Compliance Evidence Center", description = "Tamper-evident SHA-256 audit ledger, correlation tracing, and outbox monitoring")
public class ComplianceController {

    private final AuditService auditService;
    private final DomainEventService domainEventService;

    @GetMapping("/logs")
    @Operation(summary = "Search audit logs with before/after diffs and correlation IDs")
    public ResponseEntity<ApiResponse<PagedResponse<AuditLog>>> searchLogs(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String correlationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(PagedResponse.from(
                auditService.searchComplianceLogs(entityType, action, actor, correlationId, PageRequest.of(page, size))
        )));
    }

    @GetMapping("/verify-chain")
    @Operation(summary = "Verify tamper-evident SHA-256 hash chain integrity across all chained audit entries")
    public ResponseEntity<ApiResponse<ComplianceDto.ChainIntegrityReport>> verifyChain() {
        return ResponseEntity.ok(ApiResponse.ok(auditService.verifyChainIntegrity()));
    }

    @GetMapping("/summary")
    @Operation(summary = "Compliance summary combining SHA-256 ledger status and domain event outbox counts")
    public ResponseEntity<ApiResponse<ComplianceDto.ComplianceSummaryResponse>> summary() {
        return ResponseEntity.ok(ApiResponse.ok(new ComplianceDto.ComplianceSummaryResponse(
                auditService.verifyChainIntegrity(),
                domainEventService.countByStatus("PENDING") + domainEventService.countByStatus("RETRY"),
                domainEventService.countByStatus("FAILED"),
                domainEventService.countByStatus("PROCESSED")
        )));
    }

    @GetMapping("/export")
    @Operation(summary = "Export compliance audit evidence ledger as CSV")
    public ResponseEntity<byte[]> exportComplianceCsv(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String correlationId
    ) {
        String csv = auditService.exportComplianceCsv(entityType, action, actor, correlationId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"compliance_evidence_ledger.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/events")
    @Operation(summary = "Monitor transactional domain events outbox")
    public ResponseEntity<ApiResponse<PagedResponse<DomainEventOutbox>>> listOutboxEvents(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(PagedResponse.from(
                domainEventService.listEvents(status, PageRequest.of(page, size))
        )));
    }

    @PostMapping("/events/process")
    @Operation(summary = "Dispatch due pending/retry domain events from the transactional outbox")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> processOutbox() {
        int count = domainEventService.processPendingEvents();
        return ResponseEntity.ok(ApiResponse.ok("Outbox batch processed.", Map.of("processedCount", count)));
    }

    @PostMapping("/events/{id}/retry")
    @Operation(summary = "Retry a failed or pending domain event")
    public ResponseEntity<ApiResponse<DomainEventOutbox>> retryOutboxEvent(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok("Outbox event retried.", domainEventService.retryEvent(id)));
    }
}
