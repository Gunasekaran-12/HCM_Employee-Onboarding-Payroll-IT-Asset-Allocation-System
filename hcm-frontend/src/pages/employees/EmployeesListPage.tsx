import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { UserPlus, Filter, MoreHorizontal, Edit, Eye, UserMinus } from 'lucide-react';
import { useAuth } from '@/features/auth/AuthContext';
import { useEmployees, useUpdateEmployeeStatus } from '@/hooks/useEmployees';
import { Employee, Department, EmploymentStatus } from '@/types/employee.types';
import { DEPARTMENTS, EMPLOYMENT_STATUSES, HR_ROLES } from '@/constants';
import { Button } from '@/components/common/Button';
import { Badge } from '@/components/common/Badge';
import { SearchInput } from '@/components/forms/SearchInput';
import { DataTable, Column } from '@/components/tables/DataTable';
import { ConfirmationDialog } from '@/components/common/ConfirmationDialog';
import { EmployeeFormModal } from '@/features/employees/EmployeeFormModal';
import { formatDate, formatEnum } from '@/utils/formatters';

export const EmployeesListPage: React.FC = () => {
  const navigate = useNavigate();
  const { hasAnyRole } = useAuth();
  const canEditEmployees = hasAnyRole(HR_ROLES);

  // Filters & Pagination State
  const [search, setSearch] = useState('');
  const [department, setDepartment] = useState<Department | 'ALL'>('ALL');
  const [status, setStatus] = useState<EmploymentStatus | 'ALL'>('ALL');
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);

  // Modals state
  const [isFormModalOpen, setIsFormModalOpen] = useState(false);
  const [employeeToEdit, setEmployeeToEdit] = useState<Employee | null>(null);
  const [employeeToStatusChange, setEmployeeToStatusChange] = useState<Employee | null>(null);
  const [activeMenuEmployeeId, setActiveMenuEmployeeId] = useState<string | null>(null);

  // Queries & Mutations
  const { data: pageData, isLoading, error, refetch } = useEmployees({
    search: search.trim() ? search.trim() : undefined,
    department: department === 'ALL' ? undefined : department,
    status: status === 'ALL' ? undefined : status,
    page,
    size,
  });

  const updateStatusMutation = useUpdateEmployeeStatus();

  const handleEdit = (employee: Employee) => {
    setActiveMenuEmployeeId(null);
    setEmployeeToEdit(employee);
    setIsFormModalOpen(true);
  };

  const handleCreate = () => {
    setEmployeeToEdit(null);
    setIsFormModalOpen(true);
  };

  const handleConfirmTerminate = async () => {
    if (!employeeToStatusChange) return;
    await updateStatusMutation.mutateAsync({
      id: employeeToStatusChange.id,
      status: 'TERMINATED',
      reason: 'Administrative termination via portal',
    });
    setEmployeeToStatusChange(null);
  };

  const getStatusBadge = (empStatus: EmploymentStatus) => {
    switch (empStatus) {
      case 'ACTIVE':
        return <Badge variant="success">Active</Badge>;
      case 'PROBATION':
        return <Badge variant="warning">Probation</Badge>;
      case 'NOTICE_PERIOD':
        return <Badge variant="warning">Notice Period</Badge>;
      case 'ON_LEAVE':
        return <Badge variant="brand">On Leave</Badge>;
      case 'TERMINATED':
      default:
        return <Badge variant="danger">Terminated</Badge>;
    }
  };

  const columns: Column<Employee>[] = [
    {
      key: 'employeeCode',
      header: 'Code',
      render: (emp) => (
        <span className="font-mono text-xs font-semibold text-slate-800">
          {emp.employeeCode || `EMP-${emp.id.slice(0, 5)}`}
        </span>
      ),
    },
    {
      key: 'name',
      header: 'Employee Name & Email',
      render: (emp) => (
        <div className="flex flex-col">
          <span className="font-semibold text-slate-900">
            {emp.firstName} {emp.lastName}
          </span>
          <span className="text-xs text-slate-500">{emp.email}</span>
        </div>
      ),
    },
    {
      key: 'department',
      header: 'Department & Role',
      render: (emp) => (
        <div className="flex flex-col">
          <span className="font-medium text-slate-800">{formatEnum(emp.department)}</span>
          <span className="text-xs text-slate-500">{emp.designation}</span>
        </div>
      ),
    },
    {
      key: 'joiningDate',
      header: 'Joining Date',
      render: (emp) => (
        <span className="text-slate-600 text-xs">
          {formatDate(emp.joiningDate)}
        </span>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      render: (emp) => getStatusBadge(emp.status),
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'right',
      render: (emp) => (
        <div className="relative inline-block text-left" onClick={(e) => e.stopPropagation()}>
          <button
            type="button"
            onClick={() =>
              setActiveMenuEmployeeId(activeMenuEmployeeId === emp.id ? null : emp.id)
            }
            className="p-1 rounded-md text-slate-400 hover:text-slate-700 hover:bg-slate-100 transition-colors"
            aria-label="Actions"
          >
            <MoreHorizontal className="w-4 h-4" />
          </button>

          {activeMenuEmployeeId === emp.id && (
            <div className="absolute right-0 mt-1 w-40 rounded-lg bg-white shadow-lg border border-slate-200 py-1 z-30 animate-in fade-in">
              <button
                type="button"
                onClick={() => {
                  setActiveMenuEmployeeId(null);
                  navigate(`/employees/${emp.id}`);
                }}
                className="flex w-full items-center gap-2 px-3 py-1.5 text-xs text-slate-700 hover:bg-slate-50"
              >
                <Eye className="w-3.5 h-3.5 text-slate-400" />
                View Profile
              </button>
              {canEditEmployees && (
                <button
                  type="button"
                  onClick={() => handleEdit(emp)}
                  className="flex w-full items-center gap-2 px-3 py-1.5 text-xs text-slate-700 hover:bg-slate-50"
                >
                  <Edit className="w-3.5 h-3.5 text-slate-400" />
                  Edit Record
                </button>
              )}
              {canEditEmployees && emp.status !== 'TERMINATED' && (
                <button
                  type="button"
                  onClick={() => {
                    setActiveMenuEmployeeId(null);
                    setEmployeeToStatusChange(emp);
                  }}
                  className="flex w-full items-center gap-2 px-3 py-1.5 text-xs text-rose-600 hover:bg-rose-50"
                >
                  <UserMinus className="w-3.5 h-3.5 text-rose-500" />
                  Terminate
                </button>
              )}
            </div>
          )}
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      {/* Header and Add Action */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 pb-2 border-b border-slate-200">
        <div>
          <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
            Employee Directory
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Manage organization personnel, department assignments, and employment lifecycles.
          </p>
        </div>
        {canEditEmployees && (
          <Button
            variant="primary"
            onClick={handleCreate}
            leftIcon={<UserPlus className="w-4 h-4" />}
          >
            Add Employee
          </Button>
        )}
      </div>

      {/* Filter and Search Bar */}
      <div className="bg-white p-4 rounded-xl border border-slate-200 shadow-xs flex flex-col md:flex-row items-center justify-between gap-4">
        <div className="w-full md:w-80">
          <SearchInput
            value={search}
            onChange={(val) => {
              setSearch(val);
              setPage(0);
            }}
            placeholder="Search by name, code, or email..."
          />
        </div>

        <div className="flex flex-wrap items-center gap-3 w-full md:w-auto">
          <div className="flex items-center gap-1.5 text-xs text-slate-500">
            <Filter className="w-3.5 h-3.5" />
            <span>Filters:</span>
          </div>

          <select
            value={department}
            onChange={(e) => {
              setDepartment(e.target.value as Department | 'ALL');
              setPage(0);
            }}
            className="text-xs bg-slate-50 border border-slate-200 rounded-lg px-2.5 py-1.5 text-slate-700 focus:outline-none focus:ring-1 focus:ring-navy-800"
          >
            <option value="ALL">All Departments</option>
            {DEPARTMENTS.map((dept) => (
              <option key={dept.value} value={dept.value}>
                {dept.label}
              </option>
            ))}
          </select>

          <select
            value={status}
            onChange={(e) => {
              setStatus(e.target.value as EmploymentStatus | 'ALL');
              setPage(0);
            }}
            className="text-xs bg-slate-50 border border-slate-200 rounded-lg px-2.5 py-1.5 text-slate-700 focus:outline-none focus:ring-1 focus:ring-navy-800"
          >
            <option value="ALL">All Statuses</option>
            {EMPLOYMENT_STATUSES.map((st) => (
              <option key={st.value} value={st.value}>
                {st.label}
              </option>
            ))}
          </select>
        </div>
      </div>

      {/* Employees Data Table */}
      <DataTable<Employee>
        columns={columns}
        data={pageData?.content || []}
        isLoading={isLoading}
        error={error}
        onRetry={() => refetch()}
        emptyTitle="No employees found"
        emptyDescription="No employee records match the selected filters. Click 'Add Employee' to register personnel."
        onRowClick={(emp) => navigate(`/employees/${emp.id}`)}
        keyExtractor={(emp) => emp.id}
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

      {/* Create / Edit Employee Form Modal */}
      <EmployeeFormModal
        isOpen={isFormModalOpen}
        onClose={() => {
          setIsFormModalOpen(false);
          setEmployeeToEdit(null);
        }}
        employeeToEdit={employeeToEdit}
      />

      {/* Status Change / Termination Confirmation Dialog */}
      <ConfirmationDialog
        isOpen={Boolean(employeeToStatusChange)}
        onClose={() => setEmployeeToStatusChange(null)}
        onConfirm={handleConfirmTerminate}
        title="Terminate Employment"
        message={`Are you certain you want to terminate employment for ${employeeToStatusChange?.firstName} ${employeeToStatusChange?.lastName}? This action marks their account as inactive and initiates IT asset recovery.`}
        confirmText="Confirm Termination"
        isDestructive={true}
        isLoading={updateStatusMutation.isPending}
      />
    </div>
  );
};

