import React, { useState } from 'react';
import {
  Activity,
  Download,
  RefreshCw,
  ShieldAlert,
  ShieldCheck,
} from 'lucide-react';
import {
  useComplianceLogs,
  useComplianceSummary,
  useOutboxEvents,
  useProcessOutbox,
  useRetryOutboxEvent,
} from '@/hooks/useEnterprise';
import { complianceApi } from '@/services/api';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/common/Card';
import { Badge } from '@/components/common/Badge';
import { Button } from '@/components/common/Button';
import { InputField } from '@/components/forms/InputField';
import { ErrorBanner } from '@/components/feedback/ErrorBanner';
import { LoadingSpinner } from '@/components/feedback/LoadingSpinner';
import { formatDate } from '@/utils/formatters';
import { toast } from 'sonner';

export const ComplianceCenterPage: React.FC = () => {
  const [entityTypeFilter, setEntityTypeFilter] = useState('');
  const [actorFilter, setActorFilter] = useState('');
  const [corrFilter, setCorrFilter] = useState('');
  const [page, setPage] = useState(0);

  const { data: summary, isLoading: loadingSummary, error, refetch } = useComplianceSummary();
  const { data: logsPage, isLoading: loadingLogs } = useComplianceLogs({
    entityType: entityTypeFilter || undefined,
    actor: actorFilter || undefined,
    correlationId: corrFilter || undefined,
    page,
    size: 15,
  });
  const { data: outboxPage } = useOutboxEvents({ page: 0, size: 10 });
  const processOutboxMutation = useProcessOutbox();
  const retryEventMutation = useRetryOutboxEvent();

  const handleExportCsv = async () => {
    try {
      const blob = await complianceApi.exportCsv({
        entityType: entityTypeFilter || undefined,
        actor: actorFilter || undefined,
        correlationId: corrFilter || undefined,
      });
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `compliance_evidence_ledger_${new Date().toISOString().slice(0, 10)}.csv`;
      a.click();
      window.URL.revokeObjectURL(url);
      toast.success('Compliance evidence CSV exported.');
    } catch (err: unknown) {
      toast.error(err instanceof Error ? err.message : 'Failed to export compliance evidence.');
    }
  };

  if (loadingSummary && !summary) {
    return (
      <div className="min-h-[50vh] flex items-center justify-center">
        <LoadingSpinner size="lg" message="Verifying SHA-256 Compliance Chain..." />
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 pb-2 border-b border-slate-200">
        <div>
          <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
            Compliance Evidence Center & Outbox Telemetry
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Tamper-evident SHA-256 chained audit ledger, X-Correlation-ID request traceability, and domain event delivery health.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button variant="outline" size="sm" onClick={() => refetch()} leftIcon={<RefreshCw className="w-4 h-4" />}>
            Verify Chain
          </Button>
          <Button variant="primary" size="sm" onClick={handleExportCsv} leftIcon={<Download className="w-4 h-4" />}>
            Export Evidence CSV
          </Button>
        </div>
      </div>

      {error && <ErrorBanner error={error} title="Failed to verify compliance ledger" onRetry={() => refetch()} />}

      {summary && (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          <Card>
            <CardContent className="p-4">
              <p className="text-[11px] uppercase font-semibold text-slate-500">SHA-256 Ledger Integrity</p>
              <div className="flex items-center justify-between mt-1.5">
                <Badge variant={summary.integrity.valid ? 'success' : 'danger'}>
                  {summary.integrity.valid ? 'VERIFIED INTACT' : 'INTEGRITY VIOLATION'}
                </Badge>
                {summary.integrity.valid ? (
                  <ShieldCheck className="w-5 h-5 text-emerald-600" />
                ) : (
                  <ShieldAlert className="w-5 h-5 text-rose-600" />
                )}
              </div>
              <p className="text-[11px] text-slate-500 mt-1">
                {summary.integrity.chainedLogs} chained / {summary.integrity.totalLogs} total logs
              </p>
            </CardContent>
          </Card>
          <Card>
            <CardContent className="p-4">
              <p className="text-[11px] uppercase font-semibold text-slate-500">Outbox Processed</p>
              <div className="flex items-center justify-between mt-1">
                <span className="text-2xl font-bold text-emerald-700">{summary.processedOutboxEvents}</span>
                <Activity className="w-5 h-5 text-emerald-600" />
              </div>
            </CardContent>
          </Card>
          <Card>
            <CardContent className="p-4">
              <p className="text-[11px] uppercase font-semibold text-slate-500">Pending / Retrying</p>
              <div className="flex items-center justify-between mt-1">
                <span className="text-2xl font-bold text-amber-700">{summary.pendingOutboxEvents}</span>
                <Badge variant="warning">Queue</Badge>
              </div>
            </CardContent>
          </Card>
          <Card>
            <CardContent className="p-4">
              <p className="text-[11px] uppercase font-semibold text-slate-500">Failed Outbox Events</p>
              <div className="flex items-center justify-between mt-1">
                <span className="text-2xl font-bold text-rose-700">{summary.failedOutboxEvents}</span>
                <Badge variant={summary.failedOutboxEvents > 0 ? 'danger' : 'slate'}>Dead Letter</Badge>
              </div>
            </CardContent>
          </Card>
        </div>
      )}

      {summary && (
        <div
          className={`p-3.5 rounded-xl border text-xs flex flex-wrap items-center justify-between gap-2 ${
            summary.integrity.valid
              ? 'bg-emerald-50/70 border-emerald-200 text-emerald-900'
              : 'bg-rose-50 border-rose-200 text-rose-900'
          }`}
        >
          <span>{summary.integrity.message}</span>
          {summary.integrity.latestChecksumSha256 && (
            <span className="font-mono text-[11px] bg-white/80 px-2 py-0.5 rounded border border-slate-200">
              Head SHA-256: {summary.integrity.latestChecksumSha256.slice(0, 16)}…
            </span>
          )}
        </div>
      )}

      <Card>
        <CardHeader>
          <div>
            <CardTitle>Tamper-Evident Audit Evidence Ledger</CardTitle>
            <CardDescription>Search by entity domain, actor identity, or X-Correlation-ID trace token</CardDescription>
          </div>
        </CardHeader>
        <CardContent className="p-4 space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <InputField
              label="Entity Type"
              placeholder="e.g. EMPLOYEE, PAYROLL, ASSET"
              value={entityTypeFilter}
              onChange={(e) => {
                setEntityTypeFilter(e.target.value);
                setPage(0);
              }}
            />
            <InputField
              label="Actor Email / Username"
              placeholder="e.g. hr.admin@company.com"
              value={actorFilter}
              onChange={(e) => {
                setActorFilter(e.target.value);
                setPage(0);
              }}
            />
            <InputField
              label="Correlation ID"
              placeholder="UUID or custom X-Correlation-ID"
              value={corrFilter}
              onChange={(e) => {
                setCorrFilter(e.target.value);
                setPage(0);
              }}
            />
          </div>

          <div className="overflow-x-auto border border-slate-200 rounded-lg">
            <table className="w-full text-left border-collapse text-xs">
              <thead className="bg-slate-50 border-b border-slate-200 text-slate-500 uppercase text-[11px]">
                <tr>
                  <th className="py-2.5 px-3">Timestamp</th>
                  <th className="py-2.5 px-3">Action / Entity</th>
                  <th className="py-2.5 px-3">Actor</th>
                  <th className="py-2.5 px-3">Before → After Diff</th>
                  <th className="py-2.5 px-3">Correlation / SHA-256</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {loadingLogs ? (
                  <tr>
                    <td colSpan={5} className="py-8 text-center text-slate-400">
                      Querying audit ledger...
                    </td>
                  </tr>
                ) : (logsPage?.content || []).length === 0 ? (
                  <tr>
                    <td colSpan={5} className="py-8 text-center text-slate-400">
                      No audit records match your filter.
                    </td>
                  </tr>
                ) : (
                  logsPage!.content.map((log) => (
                    <tr key={log.id} className="hover:bg-slate-50/70">
                      <td className="py-2.5 px-3 font-mono text-[11px] text-slate-500 whitespace-nowrap">
                        {formatDate(log.createdAt)}
                      </td>
                      <td className="py-2.5 px-3">
                        <span className="font-semibold text-slate-900">{log.action}</span>
                        <div className="text-[11px] text-slate-500">{log.entityType}</div>
                      </td>
                      <td className="py-2.5 px-3">
                        <span className="text-slate-800">{log.actorName}</span>
                        {log.actorRole && <Badge variant="slate" size="sm" className="ml-1.5">{log.actorRole}</Badge>}
                      </td>
                      <td className="py-2.5 px-3 max-w-md">
                        {log.previousValue || log.newValue ? (
                          <div className="text-[11px]">
                            <span className="text-rose-700 line-through mr-1.5">{log.previousValue || '—'}</span>
                            <span className="text-emerald-700 font-medium">{log.newValue || '—'}</span>
                          </div>
                        ) : (
                          <span className="text-slate-600">{log.details}</span>
                        )}
                        {log.reason && <p className="text-[11px] text-slate-400 mt-0.5">Reason: {log.reason}</p>}
                      </td>
                      <td className="py-2.5 px-3 font-mono text-[11px] text-slate-500">
                        <div>Corr: {log.correlationId ? log.correlationId.slice(0, 12) + '…' : '—'}</div>
                        <div>
                          Hash: {log.checksumSha256 ? log.checksumSha256.slice(0, 12) + '…' : 'Legacy'}
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>

          {logsPage && logsPage.totalPages > 1 && (
            <div className="flex items-center justify-between text-xs text-slate-500">
              <span>
                Page {logsPage.number + 1} of {logsPage.totalPages} ({logsPage.totalElements} entries)
              </span>
              <div className="flex gap-2">
                <Button size="sm" variant="outline" disabled={logsPage.first} onClick={() => setPage((p) => p - 1)}>
                  Previous
                </Button>
                <Button size="sm" variant="outline" disabled={logsPage.last} onClick={() => setPage((p) => p + 1)}>
                  Next
                </Button>
              </div>
            </div>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <div>
            <CardTitle>Transactional Domain Events Outbox</CardTitle>
            <CardDescription>Idempotent cross-module events with retry telemetry</CardDescription>
          </div>
          <Button
            size="sm"
            variant="outline"
            isLoading={processOutboxMutation.isPending}
            onClick={() => processOutboxMutation.mutate()}
          >
            Process Pending Batch
          </Button>
        </CardHeader>
        <CardContent className="p-0 overflow-x-auto">
          <table className="w-full text-left border-collapse text-xs">
            <thead className="bg-slate-50 border-b border-slate-200 text-slate-500 uppercase text-[11px]">
              <tr>
                <th className="py-2.5 px-4">Event Type</th>
                <th className="py-2.5 px-4">Aggregate</th>
                <th className="py-2.5 px-4">Idempotency Key</th>
                <th className="py-2.5 px-4">Status / Retries</th>
                <th className="py-2.5 px-4 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {(outboxPage?.content || []).map((ev) => (
                <tr key={ev.id} className="hover:bg-slate-50/70">
                  <td className="py-2.5 px-4 font-semibold text-slate-900">{ev.eventType}</td>
                  <td className="py-2.5 px-4 text-slate-600">{ev.aggregateType}</td>
                  <td className="py-2.5 px-4 font-mono text-[11px] text-slate-500">{ev.idempotencyKey}</td>
                  <td className="py-2.5 px-4">
                    <Badge
                      variant={
                        ev.status === 'PROCESSED'
                          ? 'success'
                          : ev.status === 'FAILED'
                          ? 'danger'
                          : 'warning'
                      }
                    >
                      {ev.status} ({ev.retryCount}/{ev.maxRetries})
                    </Badge>
                    {ev.lastError && <p className="text-[11px] text-rose-600 mt-0.5">{ev.lastError}</p>}
                  </td>
                  <td className="py-2.5 px-4 text-right">
                    {ev.status !== 'PROCESSED' && (
                      <Button
                        size="sm"
                        variant="outline"
                        isLoading={retryEventMutation.isPending}
                        onClick={() => retryEventMutation.mutate(ev.id)}
                      >
                        Retry
                      </Button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </CardContent>
      </Card>
    </div>
  );
};
