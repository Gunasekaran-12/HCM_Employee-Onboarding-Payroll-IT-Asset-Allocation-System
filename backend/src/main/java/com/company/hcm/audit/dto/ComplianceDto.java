package com.company.hcm.audit.dto;

import java.util.List;

public final class ComplianceDto {

    private ComplianceDto() {}

    public record ChainIntegrityReport(
            boolean valid,
            long totalLogs,
            long chainedLogs,
            long legacyUnhashedLogs,
            List<String> brokenEntryIds,
            String latestChecksumSha256,
            String message
    ) {}

    public record ComplianceSummaryResponse(
            ChainIntegrityReport integrity,
            long pendingOutboxEvents,
            long failedOutboxEvents,
            long processedOutboxEvents
    ) {}
}
