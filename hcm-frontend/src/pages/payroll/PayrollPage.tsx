import React, { useState } from 'react';
import {
  Plus,
  Play,
  CheckCheck,
  FileText,
  Calendar,
  SlidersHorizontal,
} from 'lucide-react';
import { useAuth } from '@/features/auth/AuthContext';
import {
  usePayrollRuns,
  usePayrollRecords,
  useProcessPayrollRun,
  useApprovePayrollRun,
  useSalaryStructures,
} from '@/hooks/usePayroll';
import { PayrollRun, PayrollRecord, PayrollStatus, SalaryStructure } from '@/types/payroll.types';
import { FINANCE_ROLES } from '@/constants';
import { Button } from '@/components/common/Button';
import { Badge } from '@/components/common/Badge';
import { DataTable, Column } from '@/components/tables/DataTable';
import { ConfirmationDialog } from '@/components/common/ConfirmationDialog';
import { CreatePayrollRunModal } from '@/features/payroll/CreatePayrollRunModal';
import { ConfigureSalaryModal } from '@/features/payroll/ConfigureSalaryModal';
import { PayslipModal } from '@/features/payroll/PayslipModal';
import { formatCurrency, formatPayrollPeriod } from '@/utils/formatters';

export const PayrollPage: React.FC = () => {
  const { user, hasAnyRole } = useAuth();
  const isFinanceOrAdmin = hasAnyRole(FINANCE_ROLES);
  const canEditPayroll = hasAnyRole(['SUPER_ADMIN', 'FINANCE_ADMIN']);

  const [activeTab, setActiveTab] = useState<'runs' | 'records' | 'structures'>(
    isFinanceOrAdmin ? 'runs' : 'records'
  );
  const [isCreateModalOpen, setIsCreateModalOpen] = useState(false);
  const [isSalaryModalOpen, setIsSalaryModalOpen] = useState(false);
  const [selectedRecordForPayslip, setSelectedRecordForPayslip] = useState<PayrollRecord | null>(null);
  const [runToProcess, setRunToProcess] = useState<PayrollRun | null>(null);
  const [runToApprove, setRunToApprove] = useState<PayrollRun | null>(null);

  const [runsPage, setRunsPage] = useState(0);
  const [recordsPage, setRecordsPage] = useState(0);

  const { data: runsData, isLoading: isRunsLoading, error: runsError, refetch: refetchRuns } = usePayrollRuns(
    { page: runsPage, size: 10 },
    isFinanceOrAdmin
  );

  const { data: recordsData, isLoading: isRecordsLoading, error: recordsError, refetch: refetchRecords } = usePayrollRecords({
    page: recordsPage,
    size: 10,
    employeeId: isFinanceOrAdmin ? undefined : user?.id,
  });

  const { data: structures = [] } = useSalaryStructures(isFinanceOrAdmin);

  const processMutation = useProcessPayrollRun();
  const approveMutation = useApprovePayrollRun();

  const handleConfirmProcess = async () => {
    if (!runToProcess) return;
    await processMutation.mutateAsync(runToProcess.id);
    setRunToProcess(null);
  };

  const handleConfirmApprove = async () => {
    if (!runToApprove) return;
    await approveMutation.mutateAsync({
      runId: runToApprove.id,
      comments: 'Approved by authorized finance officer',
    });
    setRunToApprove(null);
  };

  const getStatusBadge = (status: PayrollStatus) => {
    switch (status) {
      case 'APPROVED':
      case 'PAID':
        return <Badge variant="success">Approved & Disbursed</Badge>;
      case 'PROCESSING':
        return <Badge variant="warning">Awaiting Approval</Badge>;
      case 'REJECTED':
        return <Badge variant="danger">Rejected</Badge>;
      case 'DRAFT':
      default:
        return <Badge variant="slate">Draft</Badge>;
    }
  };

  const runsColumns: Column<PayrollRun>[] = [
    {
      key: 'period',
      header: 'Payroll Cycle',
      render: (run) => (
        <div className="flex items-center gap-2">
          <Calendar className="w-4 h-4 text-slate-400" />
          <span className="font-semibold text-slate-900">{formatPayrollPeriod(run.period)}</span>
        </div>
      ),
    },
    {
      key: 'totalEmployees',
      header: 'Headcount',
      render: (run) => <span className="font-medium text-slate-700">{run.totalEmployees} Employees</span>,
    },
    {
      key: 'totalGrossPay',
      header: 'Gross Total',
      render: (run) => <span className="font-mono text-slate-900 font-medium">{formatCurrency(run.totalGrossPay)}</span>,
    },
    {
      key: 'totalDeductions',
      header: 'Deductions (PF/PT/TDS)',
      render: (run) => <span className="font-mono text-rose-600 font-medium">{formatCurrency(run.totalDeductions)}</span>,
    },
    {
      key: 'totalNetPay',
      header: 'Net Payable',
      render: (run) => <span className="font-mono font-bold text-emerald-600">{formatCurrency(run.totalNetPay)}</span>,
    },
    {
      key: 'status',
      header: 'Status',
      render: (run) => getStatusBadge(run.status),
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'right',
      render: (run) => (
        <div className="flex items-center justify-end gap-2" onClick={(e) => e.stopPropagation()}>
          {run.status === 'DRAFT' && canEditPayroll && (
            <Button
              variant="outline"
              size="sm"
              onClick={() => setRunToProcess(run)}
              leftIcon={<Play className="w-3.5 h-3.5" />}
            >
              Calculate
            </Button>
          )}
          {run.status === 'PROCESSING' && isFinanceOrAdmin && (
            <Button
              variant="primary"
              size="sm"
              onClick={() => setRunToApprove(run)}
              leftIcon={<CheckCheck className="w-3.5 h-3.5" />}
            >
              Approve Run
            </Button>
          )}
        </div>
      ),
    },
  ];

  const recordsColumns: Column<PayrollRecord>[] = [
    {
      key: 'employee',
      header: 'Employee & Code',
      render: (rec) => (
        <div className="flex flex-col">
          <span className="font-semibold text-slate-900">{rec.employeeName}</span>
          <span className="font-mono text-xs text-slate-500">{rec.employeeCode}</span>
        </div>
      ),
    },
    {
      key: 'period',
      header: 'Period',
      render: (rec) => <span className="text-xs text-slate-700">{formatPayrollPeriod(rec.period)}</span>,
    },
    {
      key: 'grossSalary',
      header: 'Gross Salary',
      render: (rec) => <span className="font-mono text-slate-900 font-medium">{formatCurrency(rec.grossSalary)}</span>,
    },
    {
      key: 'totalDeductions',
      header: 'Deductions',
      render: (rec) => <span className="font-mono text-rose-600 font-medium">{formatCurrency(rec.totalDeductions)}</span>,
    },
    {
      key: 'netSalary',
      header: 'Take-Home Pay',
      render: (rec) => <span className="font-mono font-bold text-emerald-600">{formatCurrency(rec.netSalary)}</span>,
    },
    {
      key: 'actions',
      header: 'Statement',
      align: 'right',
      render: (rec) => (
        <Button
          variant="outline"
          size="sm"
          onClick={() => setSelectedRecordForPayslip(rec)}
          leftIcon={<FileText className="w-3.5 h-3.5" />}
        >
          View Payslip
        </Button>
      ),
    },
  ];

  const structureColumns: Column<SalaryStructure>[] = [
    { key: 'code', header: 'Band Code', render: (s) => <span className="font-mono font-bold text-slate-900">{s.code}</span> },
    { key: 'name', header: 'Structure Name', render: (s) => <span className="font-semibold text-slate-900">{s.name}</span> },
    { key: 'basic', header: 'Basic / HRA / Allow.', render: (s) => <span className="text-xs text-slate-700">{s.basicPercent}% / {s.hraPercent}% / {s.allowancePercent}%</span> },
    { key: 'pf', header: 'PF % / PT / TDS %', render: (s) => <span className="text-xs text-slate-700">{s.pfPercent}% / {formatCurrency(s.professionalTax)} / {s.defaultTdsPercent}%</span> },
    { key: 'status', header: 'Status', render: (s) => <Badge variant={s.active ? 'success' : 'slate'}>{s.active ? 'Active' : 'Inactive'}</Badge> },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 pb-2 border-b border-slate-200">
        <div>
          <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
            Payroll & Compensation
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Decimal-safe BigDecimal payroll cycles, configurable salary structures, and PDF payslips.
          </p>
        </div>

        {canEditPayroll && (
          <div className="flex flex-wrap gap-2">
            <Button
              variant="outline"
              onClick={() => setIsSalaryModalOpen(true)}
              leftIcon={<SlidersHorizontal className="w-4 h-4" />}
            >
              Configure Employee Salary
            </Button>
            <Button
              variant="primary"
              onClick={() => setIsCreateModalOpen(true)}
              leftIcon={<Plus className="w-4 h-4" />}
            >
              New Payroll Cycle
            </Button>
          </div>
        )}
      </div>

      {isFinanceOrAdmin && (
        <div className="flex border-b border-slate-200 gap-6 overflow-x-auto">
          <button
            type="button"
            onClick={() => setActiveTab('runs')}
            className={`pb-3 text-sm font-semibold border-b-2 transition-colors whitespace-nowrap ${activeTab === 'runs' ? 'border-brand-600 text-brand-600' : 'border-transparent text-slate-500 hover:text-slate-800'
              }`}
          >
            Payroll Cycles & Runs
          </button>
          <button
            type="button"
            onClick={() => setActiveTab('records')}
            className={`pb-3 text-sm font-semibold border-b-2 transition-colors whitespace-nowrap ${activeTab === 'records' ? 'border-brand-600 text-brand-600' : 'border-transparent text-slate-500 hover:text-slate-800'
              }`}
          >
            Payslips & Records
          </button>
          <button
            type="button"
            onClick={() => setActiveTab('structures')}
            className={`pb-3 text-sm font-semibold border-b-2 transition-colors whitespace-nowrap ${activeTab === 'structures' ? 'border-brand-600 text-brand-600' : 'border-transparent text-slate-500 hover:text-slate-800'
              }`}
          >
            Salary Structures
          </button>
        </div>
      )}

      {isFinanceOrAdmin && activeTab === 'runs' && (
        <DataTable<PayrollRun>
          columns={runsColumns}
          data={runsData?.content || []}
          isLoading={isRunsLoading}
          error={runsError}
          onRetry={() => refetchRuns()}
          emptyTitle="No payroll cycles initialized"
          emptyDescription="Click 'New Payroll Cycle' to calculate monthly disbursements."
          keyExtractor={(run) => run.id}
          pagination={{
            currentPage: runsData?.number ?? runsPage,
            totalPages: runsData?.totalPages ?? 1,
            totalElements: runsData?.totalElements ?? 0,
            pageSize: 10,
            onPageChange: (newPage) => setRunsPage(newPage),
          }}
        />
      )}

      {(!isFinanceOrAdmin || activeTab === 'records') && (
        <DataTable<PayrollRecord>
          columns={recordsColumns}
          data={recordsData?.content || []}
          isLoading={isRecordsLoading}
          error={recordsError}
          onRetry={() => refetchRecords()}
          emptyTitle="No payroll records found"
          emptyDescription="There are no compensation statements available for your profile."
          keyExtractor={(rec) => rec.id}
          pagination={{
            currentPage: recordsData?.number ?? recordsPage,
            totalPages: recordsData?.totalPages ?? 1,
            totalElements: recordsData?.totalElements ?? 0,
            pageSize: 10,
            onPageChange: (newPage) => setRecordsPage(newPage),
          }}
        />
      )}

      {isFinanceOrAdmin && activeTab === 'structures' && (
        <DataTable<SalaryStructure>
          columns={structureColumns}
          data={structures}
          keyExtractor={(s) => s.id}
          emptyTitle="No salary structures configured"
        />
      )}

      <CreatePayrollRunModal isOpen={isCreateModalOpen} onClose={() => setIsCreateModalOpen(false)} />
      <ConfigureSalaryModal isOpen={isSalaryModalOpen} onClose={() => setIsSalaryModalOpen(false)} />
      <PayslipModal
        isOpen={Boolean(selectedRecordForPayslip)}
        onClose={() => setSelectedRecordForPayslip(null)}
        record={selectedRecordForPayslip}
      />

      <ConfirmationDialog
        isOpen={Boolean(runToProcess)}
        onClose={() => setRunToProcess(null)}
        onConfirm={handleConfirmProcess}
        title="Execute Payroll Calculation"
        message={`Trigger BigDecimal payroll calculations for ${runToProcess?.period}?`}
        confirmText="Execute Calculation"
        isLoading={processMutation.isPending}
      />

      <ConfirmationDialog
        isOpen={Boolean(runToApprove)}
        onClose={() => setRunToApprove(null)}
        onConfirm={handleConfirmApprove}
        title="Approve Payroll Disbursement"
        message={`Approve payroll for ${runToApprove?.period}? Once approved, the payroll run is immutable.`}
        confirmText="Authorize & Approve"
        isLoading={approveMutation.isPending}
      />
    </div>
  );
};
