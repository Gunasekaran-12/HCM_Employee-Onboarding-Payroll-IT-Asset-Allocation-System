package com.company.hcm.audit.service;

import com.company.hcm.audit.dto.ComplianceDto;
import com.company.hcm.audit.entity.AuditLog;
import com.company.hcm.audit.repository.AuditLogRepository;
import com.company.hcm.common.util.HashUtil;
import com.company.hcm.security.filter.RequestCorrelationFilter;
import com.company.hcm.security.principal.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuditService {

    public static final String GENESIS_HASH = "GENESIS";

    private final AuditLogRepository auditLogRepository;
    private final Object chainLock = new Object();

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String action, String entityType, String entityId, String details) {
        persistCurrentActor(action, entityType, entityId, details, null, null, null, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String action, String entityType, String entityId, String details, String ipAddress) {
        persistCurrentActor(action, entityType, entityId, details, null, null, null, ipAddress);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordWithDiff(
            String action,
            String entityType,
            String entityId,
            String previousValue,
            String newValue,
            String reason,
            String details
    ) {
        persistCurrentActor(action, entityType, entityId, details, previousValue, newValue, reason, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordExplicit(String action, String actorId, String actorName, String actorRole,
                               String entityType, String entityId, String details, String ipAddress) {
        persistChainedEntry(action, actorId, actorName, actorRole, entityType, entityId,
                details, null, null, null, ipAddress, MDC.get(RequestCorrelationFilter.MDC_KEY));
    }

    private void persistCurrentActor(
            String action,
            String entityType,
            String entityId,
            String details,
            String previousValue,
            String newValue,
            String reason,
            String ipAddress
    ) {
        String actorId = null;
        String actorName = "SYSTEM";
        String actorRole = "SYSTEM";

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()) {
            Object principal = auth.getPrincipal();
            if (principal instanceof UserPrincipal up) {
                actorId = up.getId();
                actorName = up.getEmail();
                actorRole = up.getPrimaryRole();
            } else if (principal != null && !"anonymousUser".equals(principal.toString())) {
                actorName = principal.toString();
            }
        }

        persistChainedEntry(action, actorId, actorName, actorRole, entityType, entityId,
                details, previousValue, newValue, reason, ipAddress, MDC.get(RequestCorrelationFilter.MDC_KEY));
    }

    private void persistChainedEntry(
            String action,
            String actorId,
            String actorName,
            String actorRole,
            String entityType,
            String entityId,
            String details,
            String previousValue,
            String newValue,
            String reason,
            String ipAddress,
            String correlationId
    ) {
        String safeDetails = truncate(details, 1000);
        String safePrev = truncate(previousValue, 1000);
        String safeNew = truncate(newValue, 1000);
        String safeReason = truncate(reason, 500);
        String safeCorr = truncate(correlationId, 64);

        synchronized (chainLock) {
            String prevHash = resolveLatestChainHash();
            String checksum = computeChecksum(
                    prevHash, action, actorName, entityType, entityId,
                    safeDetails, safePrev, safeNew, safeReason, safeCorr
            );

            AuditLog entry = AuditLog.builder()
                    .action(action)
                    .actorId(actorId)
                    .actorName(actorName != null ? actorName : "SYSTEM")
                    .actorRole(actorRole)
                    .entityType(entityType)
                    .entityId(entityId)
                    .details(safeDetails)
                    .previousValue(safePrev)
                    .newValue(safeNew)
                    .reason(safeReason)
                    .correlationId(safeCorr)
                    .prevChecksumSha256(prevHash)
                    .checksumSha256(checksum)
                    .ipAddress(ipAddress)
                    .build();

            auditLogRepository.saveAndFlush(entry);
        }
    }

    private String resolveLatestChainHash() {
        List<AuditLog> recent = auditLogRepository.findTop30ByChecksumSha256IsNotNullOrderByCreatedAtDesc();
        if (recent.isEmpty()) {
            return GENESIS_HASH;
        }
        Set<String> referencedAsPrev = recent.stream()
                .map(AuditLog::getPrevChecksumSha256)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return recent.stream()
                .map(AuditLog::getChecksumSha256)
                .filter(Objects::nonNull)
                .filter(hash -> !referencedAsPrev.contains(hash))
                .findFirst()
                .orElse(recent.get(0).getChecksumSha256());
    }

    public String computeChecksum(
            String prevHash,
            String action,
            String actorName,
            String entityType,
            String entityId,
            String details,
            String previousValue,
            String newValue,
            String reason,
            String correlationId
    ) {
        String canonical = String.join("|",
                Objects.toString(prevHash, ""),
                Objects.toString(action, ""),
                Objects.toString(actorName, ""),
                Objects.toString(entityType, ""),
                Objects.toString(entityId, ""),
                Objects.toString(details, ""),
                Objects.toString(previousValue, ""),
                Objects.toString(newValue, ""),
                Objects.toString(reason, ""),
                Objects.toString(correlationId, "")
        );
        return HashUtil.sha256(canonical);
    }

    @Transactional(readOnly = true)
    public ComplianceDto.ChainIntegrityReport verifyChainIntegrity() {
        long total = auditLogRepository.count();
        List<AuditLog> chained = auditLogRepository.findAllByChecksumSha256IsNotNullOrderByCreatedAtAsc();
        long legacyUnhashed = total - chained.size();

        if (chained.isEmpty()) {
            return new ComplianceDto.ChainIntegrityReport(
                    true, total, 0, legacyUnhashed, List.of(), GENESIS_HASH,
                    "No cryptographically chained entries yet."
            );
        }

        Set<String> validHashes = chained.stream()
                .map(AuditLog::getChecksumSha256)
                .collect(Collectors.toSet());
        Map<String, Integer> prevRefCounts = new HashMap<>();
        List<String> brokenIds = new ArrayList<>();
        String latestChecksum = chained.get(chained.size() - 1).getChecksumSha256();

        for (AuditLog log : chained) {
            String expected = computeChecksum(
                    log.getPrevChecksumSha256(),
                    log.getAction(),
                    log.getActorName(),
                    log.getEntityType(),
                    log.getEntityId(),
                    log.getDetails(),
                    log.getPreviousValue(),
                    log.getNewValue(),
                    log.getReason(),
                    log.getCorrelationId()
            );

            boolean digestMatches = expected.equals(log.getChecksumSha256());
            String prev = log.getPrevChecksumSha256();
            boolean prevLinkValid = GENESIS_HASH.equals(prev) || (prev != null && validHashes.contains(prev));

            if (prev != null) {
                prevRefCounts.merge(prev, 1, Integer::sum);
            }

            if (!digestMatches || !prevLinkValid) {
                brokenIds.add(log.getId());
            }
        }

        // Detect forked/broken chains (multiple entries claiming GENESIS or pointing to same predecessor)
        for (AuditLog log : chained) {
            if (!brokenIds.contains(log.getId()) && log.getPrevChecksumSha256() != null) {
                if (prevRefCounts.getOrDefault(log.getPrevChecksumSha256(), 0) > 1) {
                    brokenIds.add(log.getId());
                }
            }
        }

        // Determine true tail checksum (node whose checksum is not referenced as prev by another)
        latestChecksum = chained.stream()
                .map(AuditLog::getChecksumSha256)
                .filter(hash -> !prevRefCounts.containsKey(hash))
                .findFirst()
                .orElse(latestChecksum);

        boolean valid = brokenIds.isEmpty();
        String msg = valid
                ? "Verified " + chained.size() + " SHA-256 chained audit records with zero integrity violations."
                : "Integrity alert: detected " + brokenIds.size() + " tampered or unlinked audit log entries.";

        return new ComplianceDto.ChainIntegrityReport(
                valid, total, chained.size(), legacyUnhashed, brokenIds, latestChecksum, msg
        );
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> findAuditTrail(String entityType, String entityId, Pageable pageable) {
        if (entityType != null && !entityType.isBlank() && entityId != null && !entityId.isBlank()) {
            return auditLogRepository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc(entityType.trim(), entityId.trim(), pageable);
        }
        if (entityType != null && !entityType.isBlank()) {
            return auditLogRepository.findByEntityTypeOrderByCreatedAtDesc(entityType.trim(), pageable);
        }
        return auditLogRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> searchComplianceLogs(
            String entityType,
            String action,
            String actor,
            String correlationId,
            Pageable pageable
    ) {
        return auditLogRepository.searchComplianceLogs(
                blankToNull(entityType),
                blankToNull(action),
                blankToNull(actor),
                blankToNull(correlationId),
                pageable
        );
    }

    @Transactional(readOnly = true)
    public String exportComplianceCsv(String entityType, String action, String actor, String correlationId) {
        StringBuilder sb = new StringBuilder(
                "Created At,Correlation ID,Action,Entity Type,Entity ID,Actor,Role,Previous Value,New Value,Reason,SHA-256 Checksum\n"
        );
        searchComplianceLogs(entityType, action, actor, correlationId, Pageable.unpaged()).forEach(log ->
                sb.append(csv(String.valueOf(log.getCreatedAt()))).append(',')
                  .append(csv(log.getCorrelationId())).append(',')
                  .append(csv(log.getAction())).append(',')
                  .append(csv(log.getEntityType())).append(',')
                  .append(csv(log.getEntityId())).append(',')
                  .append(csv(log.getActorName())).append(',')
                  .append(csv(log.getActorRole())).append(',')
                  .append(csv(log.getPreviousValue())).append(',')
                  .append(csv(log.getNewValue())).append(',')
                  .append(csv(log.getReason())).append(',')
                  .append(csv(log.getChecksumSha256())).append('\n')
        );
        return sb.toString();
    }

    private String truncate(String val, int max) {
        if (val == null) return null;
        return val.length() <= max ? val : val.substring(0, max);
    }

    private String blankToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }

    private String csv(String v) {
        if (v == null) return "";
        String cleaned = v.replace("\"", "\"\"");
        if (!cleaned.isEmpty() && "=+-@\t\r".indexOf(cleaned.charAt(0)) >= 0) {
            cleaned = "'" + cleaned;
        }
        return "\"" + cleaned + "\"";
    }
}
