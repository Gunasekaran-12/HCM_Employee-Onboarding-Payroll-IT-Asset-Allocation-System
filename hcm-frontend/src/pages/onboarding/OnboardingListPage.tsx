import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { UserPlus, Filter } from 'lucide-react';
import { useOnboardingList } from '@/hooks/useOnboarding';
import { OnboardingRecord, OnboardingStatus } from '@/types/onboarding.types';
import { Button } from '@/components/common/Button';
import { Badge } from '@/components/common/Badge';
import { DataTable, Column } from '@/components/tables/DataTable';
import { InitiateOnboardingModal } from '@/features/onboarding/InitiateOnboardingModal';
import { formatDate, formatEnum } from '@/utils/formatters';
import { useAuth } from '@/features/auth/AuthContext';
import { HR_ROLES } from '@/constants';

export const OnboardingListPage: React.FC = () => {
  const navigate = useNavigate();
  const { hasAnyRole } = useAuth();
  const canInitiate = hasAnyRole(HR_ROLES);

  const [statusFilter, setStatusFilter] = useState<OnboardingStatus | 'ALL'>('ALL');
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [isModalOpen, setIsModalOpen] = useState(false);

  const { data: pageData, isLoading, error, refetch } = useOnboardingList({
    status: statusFilter === 'ALL' ? undefined : statusFilter,
    page,
    size,
  });

  const getStatusBadge = (status: OnboardingStatus) => {
    switch (status) {
      case 'COMPLETED':
        return <Badge variant="success">Completed</Badge>;
      case 'PENDING_APPROVAL':
        return <Badge variant="warning">Pending Approval</Badge>;
      case 'IN_PROGRESS':
        return <Badge variant="brand">In Progress</Badge>;
      case 'REJECTED':
        return <Badge variant="danger">Rejected</Badge>;
      case 'PENDING':
      default:
        return <Badge variant="slate">Pending</Badge>;
    }
  };

  const columns: Column<OnboardingRecord>[] = [
    {
      key: 'candidateName',
      header: 'Candidate & Email',
      render: (record) => (
        <div className="flex flex-col">
          <span className="font-semibold text-slate-900">{record.candidateName}</span>
          <span className="text-xs text-slate-500">{record.email}</span>
        </div>
      ),
    },
    {
      key: 'department',
      header: 'Department & Designation',
      render: (record) => (
        <div className="flex flex-col">
          <span className="font-medium text-slate-800">{formatEnum(record.department)}</span>
          <span className="text-xs text-slate-500">{record.designation}</span>
        </div>
      ),
    },
    {
      key: 'expectedJoiningDate',
      header: 'Joining Date',
      render: (record) => (
        <span className="text-xs text-slate-600 font-medium">
          {formatDate(record.expectedJoiningDate)}
        </span>
      ),
    },
    {
      key: 'progressPercent',
      header: 'Checklist Progress',
      render: (record) => {
        const percent = record.progressPercent || 0;
        return (
          <div className="w-36">
            <div className="flex justify-between text-[11px] font-medium text-slate-600 mb-1">
              <span>{percent}% Completed</span>
            </div>
            <div className="w-full bg-slate-200 rounded-full h-2 overflow-hidden">
              <div
                className={`h-2 rounded-full transition-all duration-300 ${percent === 100
                    ? 'bg-emerald-500'
                    : percent > 50
                      ? 'bg-brand-500'
                      : 'bg-amber-500'
                  }`}
                style={{ width: `${percent}%` }}
              />
            </div>
          </div>
        );
      },
    },
    {
      key: 'status',
      header: 'Workflow Status',
      render: (record) => getStatusBadge(record.status),
    },
  ];

  return (
    <div className="space-y-6">
      {/* Header and Action */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 pb-2 border-b border-slate-200">
        <div>
          <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
            Onboarding Pipeline
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Track new-hire progress, provisioning task checklists across HR, IT, and Finance.
          </p>
        </div>
        {canInitiate && (
          <Button
            variant="primary"
            onClick={() => setIsModalOpen(true)}
            leftIcon={<UserPlus className="w-4 h-4" />}
          >
            Initiate Onboarding
          </Button>
        )}
      </div>

      {/* Filter Bar */}
      <div className="bg-white p-4 rounded-xl border border-slate-200 shadow-xs flex items-center justify-between">
        <div className="flex items-center gap-2">
          <Filter className="w-4 h-4 text-slate-400" />
          <span className="text-xs font-semibold text-slate-700">Filter by Status:</span>
          <select
            value={statusFilter}
            onChange={(e) => {
              setStatusFilter(e.target.value as OnboardingStatus | 'ALL');
              setPage(0);
            }}
            className="text-xs bg-slate-50 border border-slate-200 rounded-lg px-2.5 py-1.5 text-slate-700 focus:outline-none focus:ring-1 focus:ring-navy-800"
          >
            <option value="ALL">All Statuses</option>
            <option value="PENDING">Pending</option>
            <option value="IN_PROGRESS">In Progress</option>
            <option value="PENDING_APPROVAL">Pending Approval</option>
            <option value="COMPLETED">Completed</option>
            <option value="REJECTED">Rejected</option>
          </select>
        </div>
      </div>

      {/* Candidates Data Table */}
      <DataTable<OnboardingRecord>
        columns={columns}
        data={pageData?.content || []}
        isLoading={isLoading}
        error={error}
        onRetry={() => refetch()}
        emptyTitle="No candidates in onboarding"
        emptyDescription="There are currently no new hires in the onboarding pipeline. Click 'Initiate Onboarding' to register a hired candidate."
        onRowClick={(record) => navigate(`/onboarding/${record.id}`)}
        keyExtractor={(record) => record.id}
        pagination={{
          currentPage: pageData?.number ?? page,
          totalPages: pageData?.totalPages ?? 1,
          totalElements: pageData?.totalElements ?? 0,
          pageSize: size,
          onPageChange: (newPage) => setPage(newPage),
          onPageSizeChange: (newSize) => {
            setSize(newSize);
            setPage(0);
          },
        }}
      />

      {/* Initiate Modal */}
      <InitiateOnboardingModal
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
      />
    </div>
  );
};
