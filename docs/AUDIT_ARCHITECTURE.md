# Compliance Audit Architecture & Transactional Outbox

## 1. Distributed Correlation (`RequestCorrelationFilter`)
- Captures incoming `X-Correlation-ID` (validated `<=64` safe characters) or mints a fresh UUID on every request.
- Binds `correlationId` into SLF4J `MDC` and echoes `X-Correlation-ID` on every HTTP response.

## 2. Tamper-Evident SHA-256 Audit Chain (`AuditService`)
Every audited mutation stored via `record(...)`, `recordWithDiff(...)`, or `recordExplicit(...)`:
- Records `previousValue`, `newValue`, `reason`, `correlationId`, and `prevChecksumSha256` (`"GENESIS"` for first entry).
- Computes `checksumSha256 = SHA-256(prevHash|action|actorName|entityType|entityId|details|prevVal|newVal|reason|correlationId)` under a synchronized chain lock inside an independent `REQUIRES_NEW` transaction.
- `GET /api/v1/compliance/verify-chain` recomputes every chained record's digest and verifies unbroken lineage. Any unauthorized out-of-band SQL `UPDATE` or link alteration immediately triggers a violation flagging exact `brokenEntryIds`.

## 3. Transactional Outbox (`domain_events_outbox`)
- Guarantees exactly-once creation per business event via unique `idempotency_key`.
- Scheduled background worker (`DomainEventService.processPendingEvents()`) dispatches due `PENDING`/`RETRY` events into notifications, increments `retry_count` with linear backoff, marks persistent failures `FAILED`, and allows authorized retry via `POST /api/v1/compliance/events/{id}/retry`.
