import React, { useState } from 'react';
import {
  Check,
  X,
  History,
  Filter,
  FileCheck,
} from 'lucide-react';
import { usePendingApprovals, useAuditTrail, useActOnApproval } from '@/hooks/useApprovals';
import { ApprovalItem, AuditLogEntry, ApprovalCategory } from '@/types/approval.types';
import { Button } from '@/components/common/Button';
import { Badge } from '@/components/common/Badge';
import { DataTable, Column } from '@/components/tables/DataTable';
import { Modal } from '@/components/common/Modal';
import { TextareaField } from '@/components/forms/TextareaField';
import { formatDate } from '@/utils/formatters';

export const ApprovalsPage: React.FC = () => {
  const [activeTab, setActiveTab] = useState<'pending' | 'audit'>('pending');
  const [categoryFilter, setCategoryFilter] = useState<ApprovalCategory | 'ALL'>('ALL');
  const [page, setPage] = useState(0);

  // Action dialog state
  const [actionItem, setActionItem] = useState<{
    item: ApprovalItem;
    action: 'APPROVE' | 'REJECT';
  } | null>(null);
  const [actionReason, setActionReason] = useState('');

  // Queries & Mutations
  const {
    data: pendingData,
    isLoading: isPendingLoading,
    error: pendingError,
    refetch: refetchPending,
  } = usePendingApprovals({
    category: categoryFilter === 'ALL' ? undefined : categoryFilter,
    page,
    size: 10,
  });

  const {
    data: auditData,
    isLoading: isAuditLoading,
    error: auditError,
    refetch: refetchAudit,
  } = useAuditTrail({ page, size: 10 });

  const actMutation = useActOnApproval();

  const handleConfirmAction = async () => {
    if (!actionItem) return;
    await actMutation.mutateAsync({
      approvalId: actionItem.item.id,
      action: actionItem.action,
      reason: actionReason.trim() ? actionReason.trim() : undefined,
    });
    setActionItem(null);
    setActionReason('');
  };

  const getCategoryBadge = (category: ApprovalCategory) => {
    switch (category) {
      case 'ONBOARDING':
        return <Badge variant="brand">Onboarding</Badge>;
      case 'PAYROLL':
        return <Badge variant="success">Payroll</Badge>;
      case 'ASSET':
      default:
        return <Badge variant="purple">IT Asset</Badge>;
    }
  };

  const pendingColumns: Column<ApprovalItem>[] = [
    {
      key: 'category',
      header: 'Category',
      render: (item) => getCategoryBadge(item.category),
    },
    {
      key: 'title',
      header: 'Request Summary',
      render: (item) => (
        <div className="flex flex-col">
          <span className="font-semibold text-slate-900">{item.title}</span>
          <span className="text-xs text-slate-500 leading-snug">{item.description}</span>
        </div>
      ),
    },
    {
      key: 'requester',
      header: 'Requester',
      render: (item) => (
        <div className="flex flex-col">
          <span className="font-medium text-slate-800">{item.requesterName}</span>
          <span className="text-xs text-slate-400">{item.requesterRole}</span>
        </div>
      ),
    },
    {
      key: 'requestedAt',
      header: 'Submission Date',
      render: (item) => (
        <span className="text-xs text-slate-600">{formatDate(item.requestedAt)}</span>
      ),
    },
    {
      key: 'actions',
      header: 'Decision',
      align: 'right',
      render: (item) => (
        <div className="flex items-center justify-end gap-2" onClick={(e) => e.stopPropagation()}>
          <Button
            variant="outline"
            size="sm"
            onClick={() => setActionItem({ item, action: 'REJECT' })}
            className="text-rose-600 border-rose-200 hover:bg-rose-50"
            leftIcon={<X className="w-3.5 h-3.5" />}
          >
            Reject
          </Button>
          <Button
            variant="primary"
            size="sm"
            onClick={() => setActionItem({ item, action: 'APPROVE' })}
            leftIcon={<Check className="w-3.5 h-3.5" />}
          >
            Approve
          </Button>
        </div>
      ),
    },
  ];

  const auditColumns: Column<AuditLogEntry>[] = [
    {
      key: 'timestamp',
      header: 'Timestamp',
      render: (log) => (
        <span className="font-mono text-xs text-slate-600">
          {formatDate(log.createdAt || log.timestamp, 'dd MMM yyyy, HH:mm:ss')}
        </span>
      ),
    },
    {
      key: 'actor',
      header: 'Officer / Actor',
      render: (log) => (
        <div className="flex flex-col">
          <span className="font-semibold text-slate-900">{log.actorName}</span>
          <span className="text-xs text-slate-400">{log.actorRole}</span>
        </div>
      ),
    },
    {
      key: 'action',
      header: 'Action Taken',
      render: (log) => (
        <span className="font-semibold text-slate-800 font-mono text-xs">
          {log.action}
        </span>
      ),
    },
    {
      key: 'details',
      header: 'Audit Particulars',
      render: (log) => (
        <div className="flex flex-col">
          <span className="text-xs text-slate-700">{log.details}</span>
          <span className="text-[11px] text-slate-400 font-mono">
            Entity: {log.entityType} ({log.entityId})
          </span>
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      {/* Page Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 pb-2 border-b border-slate-200">
        <div>
          <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
            Approvals & Governance Audit
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Sign-off queues for onboarding verification, payroll disbursements, and hardware custody.
          </p>
        </div>
      </div>

      {/* Tabs */}
      <div className="flex border-b border-slate-200 gap-4">
        <button
          type="button"
          onClick={() => {
            setActiveTab('pending');
            setPage(0);
          }}
          className={`pb-3 text-sm font-semibold border-b-2 transition-colors flex items-center gap-2 ${activeTab === 'pending'
              ? 'border-brand-600 text-brand-600'
              : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
        >
          <FileCheck className="w-4 h-4" />
          <span>Pending Approvals</span>
        </button>
        <button
          type="button"
          onClick={() => {
            setActiveTab('audit');
            setPage(0);
          }}
          className={`pb-3 text-sm font-semibold border-b-2 transition-colors flex items-center gap-2 ${activeTab === 'audit'
              ? 'border-brand-600 text-brand-600'
              : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
        >
          <History className="w-4 h-4" />
          <span>Historical Audit Trail</span>
        </button>
      </div>

      {/* Pending Approvals View */}
      {activeTab === 'pending' && (
        <div className="space-y-4">
          <div className="bg-white p-3.5 rounded-xl border border-slate-200 shadow-xs flex items-center justify-between">
            <div className="flex items-center gap-2 text-xs">
              <Filter className="w-3.5 h-3.5 text-slate-400" />
              <span className="font-semibold text-slate-700">Category Filter:</span>
              <select
                value={categoryFilter}
                onChange={(e) => {
                  setCategoryFilter(e.target.value as ApprovalCategory | 'ALL');
                  setPage(0);
                }}
                className="bg-slate-50 border border-slate-200 rounded px-2 py-1 text-slate-700 focus:outline-none"
              >
                <option value="ALL">All Categories</option>
                <option value="ONBOARDING">Onboarding Workflows</option>
                <option value="PAYROLL">Payroll Disbursement</option>
                <option value="ASSET">IT Hardware Custody</option>
              </select>
            </div>
          </div>

          <DataTable<ApprovalItem>
            columns={pendingColumns}
            data={pendingData?.content || []}
            isLoading={isPendingLoading}
            error={pendingError}
            onRetry={() => refetchPending()}
            emptyTitle="No pending approvals"
            emptyDescription="All governance sign-off requests have been reviewed and resolved."
            keyExtractor={(item) => item.id}
            pagination={{
              currentPage: pendingData?.number ?? page,
              totalPages: pendingData?.totalPages ?? 1,
              totalElements: pendingData?.totalElements ?? 0,
              pageSize: 10,
              onPageChange: (newPage) => setPage(newPage),
            }}
          />
        </div>
      )}

      {/* Audit Trail View */}
      {activeTab === 'audit' && (
        <DataTable<AuditLogEntry>
          columns={auditColumns}
          data={auditData?.content || []}
          isLoading={isAuditLoading}
          error={auditError}
          onRetry={() => refetchAudit()}
          emptyTitle="Audit log empty"
          emptyDescription="No compliance actions have been captured in the system log."
          keyExtractor={(log) => log.id}
          pagination={{
            currentPage: auditData?.number ?? page,
            totalPages: auditData?.totalPages ?? 1,
            totalElements: auditData?.totalElements ?? 0,
            pageSize: 10,
            onPageChange: (newPage) => setPage(newPage),
          }}
        />
      )}

      {/* Action Dialog */}
      {actionItem && (
        <Modal
          isOpen={Boolean(actionItem)}
          onClose={() => setActionItem(null)}
          title={`${actionItem.action === 'APPROVE' ? 'Authorize' : 'Reject'} Request`}
          description={actionItem.item.title}
          size="sm"
        >
          <div className="space-y-4">
            <p className="text-xs text-slate-600 leading-relaxed">
              {actionItem.action === 'APPROVE'
                ? 'Confirming approval will advance the workflow and record your cryptographic decision stamp.'
                : 'Rejecting this item will send the request back to the initiator with your reason.'}
            </p>

            <TextareaField
              label={actionItem.action === 'REJECT' ? 'Reason for Rejection *' : 'Approval Remarks (Optional)'}
              required={actionItem.action === 'REJECT'}
              placeholder="Provide context for the decision record..."
              rows={3}
              value={actionReason}
              onChange={(e) => setActionReason(e.target.value)}
            />

            <div className="flex items-center justify-end gap-3 pt-3 border-t border-slate-100">
              <Button variant="outline" onClick={() => setActionItem(null)} disabled={actMutation.isPending}>
                Cancel
              </Button>
              <Button
                variant={actionItem.action === 'REJECT' ? 'danger' : 'primary'}
                onClick={handleConfirmAction}
                isLoading={actMutation.isPending}
                disabled={actionItem.action === 'REJECT' && !actionReason.trim()}
              >
                Confirm {actionItem.action === 'APPROVE' ? 'Approval' : 'Rejection'}
              </Button>
            </div>
          </div>
        </Modal>
      )}
    </div>
  );
};
