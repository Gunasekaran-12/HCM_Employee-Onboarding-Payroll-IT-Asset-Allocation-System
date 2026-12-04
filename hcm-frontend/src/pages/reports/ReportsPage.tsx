import React, { useState } from 'react';
import {
  Download,
  Users,
  UserPlus,
  CreditCard,
  Laptop,
} from 'lucide-react';
import { useAuth } from '@/features/auth/AuthContext';
import { HR_ROLES, FINANCE_ROLES, IT_ROLES } from '@/constants';
import { useEmployees } from '@/hooks/useEmployees';
import { useOnboardingList } from '@/hooks/useOnboarding';
import { usePayrollRecords } from '@/hooks/usePayroll';
import { useAssets } from '@/hooks/useAssets';
import { Card, CardHeader, CardTitle, CardDescription, CardContent, CardFooter } from '@/components/common/Card';
import { Button } from '@/components/common/Button';
import { exportToCsv } from '@/utils/export';
import { formatDate } from '@/utils/formatters';
import { toast } from 'sonner';

export const ReportsPage: React.FC = () => {
  const { hasAnyRole } = useAuth();
  const canViewEmployees = hasAnyRole([...HR_ROLES, ...FINANCE_ROLES, 'IT_ADMIN']);
  const canViewOnboarding = hasAnyRole([...HR_ROLES, ...FINANCE_ROLES, ...IT_ROLES]);
  const canViewPayroll = hasAnyRole(FINANCE_ROLES);
  const canViewAssets = hasAnyRole(IT_ROLES);

  const [downloadingReport, setDownloadingReport] = useState<string | null>(null);

  const { data: employeesData } = useEmployees({ size: 1000 }, canViewEmployees);
  const { data: onboardingData } = useOnboardingList({ size: 1000 }, canViewOnboarding);
  const { data: payrollData } = usePayrollRecords({ size: 1000 }, canViewPayroll);
  const { data: assetsData } = useAssets({ size: 1000 }, canViewAssets);

  const handleExportEmployees = () => {
    setDownloadingReport('employees');
    try {
      const employees = employeesData?.content || [];
      if (employees.length === 0) {
        toast.info('No employee data available for export');
        return;
      }
      const headers = ['Employee Code', 'First Name', 'Last Name', 'Email', 'Phone', 'Department', 'Designation', 'Joining Date', 'Status'];
      const rows = employees.map((emp) => [
        emp.employeeCode,
        emp.firstName,
        emp.lastName,
        emp.email,
        emp.phone,
        emp.department,
        emp.designation,
        formatDate(emp.joiningDate),
        emp.status,
      ]);
      exportToCsv(`HCM_Employees_Export_${new Date().toISOString().slice(0, 10)}`, headers, rows);
      toast.success('Employee directory report exported successfully');
    } finally {
      setDownloadingReport(null);
    }
  };

  const handleExportOnboarding = () => {
    setDownloadingReport('onboarding');
    try {
      const records = onboardingData?.content || [];
      if (records.length === 0) {
        toast.info('No onboarding records available for export');
        return;
      }
      const headers = ['Candidate Name', 'Email', 'Phone', 'Department', 'Designation', 'Expected Joining', 'Status', 'Progress %'];
      const rows = records.map((rec) => [
        rec.candidateName,
        rec.email,
        rec.phone,
        rec.department,
        rec.designation,
        formatDate(rec.expectedJoiningDate),
        rec.status,
        `${rec.progressPercent}%`,
      ]);
      exportToCsv(`HCM_Onboarding_Pipeline_${new Date().toISOString().slice(0, 10)}`, headers, rows);
      toast.success('Onboarding pipeline report exported');
    } finally {
      setDownloadingReport(null);
    }
  };

  const handleExportPayroll = () => {
    setDownloadingReport('payroll');
    try {
      const records = payrollData?.content || [];
      if (records.length === 0) {
        toast.info('No payroll records available for export');
        return;
      }
      const headers = ['Employee Code', 'Employee Name', 'Period', 'Department', 'Gross Salary', 'Total Deductions', 'Net Salary', 'Payment Status'];
      const rows = records.map((rec) => [
        rec.employeeCode,
        rec.employeeName,
        rec.period,
        rec.department,
        rec.grossSalary,
        rec.totalDeductions,
        rec.netSalary,
        rec.paymentStatus,
      ]);
      exportToCsv(`HCM_Payroll_Summary_${new Date().toISOString().slice(0, 10)}`, headers, rows);
      toast.success('Payroll summary exported');
    } finally {
      setDownloadingReport(null);
    }
  };

  const handleExportAssets = () => {
    setDownloadingReport('assets');
    try {
      const assets = assetsData?.content || [];
      if (assets.length === 0) {
        toast.info('No asset records available for export');
        return;
      }
      const headers = ['Asset Tag', 'Serial Number', 'Name', 'Category', 'Model', 'Status', 'Condition', 'Assignee Custodian', 'Warranty Expiry'];
      const rows = assets.map((ast) => [
        ast.assetTag,
        ast.serialNumber,
        ast.name,
        ast.type,
        ast.model,
        ast.status,
        ast.condition,
        ast.allocatedEmployeeName || 'Unassigned',
        formatDate(ast.warrantyExpiry),
      ]);
      exportToCsv(`HCM_IT_Assets_${new Date().toISOString().slice(0, 10)}`, headers, rows);
      toast.success('IT asset inventory exported');
    } finally {
      setDownloadingReport(null);
    }
  };

  return (
    <div className="space-y-6">
      <div className="pb-2 border-b border-slate-200">
        <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
          Compliance Reports & Data Exports
        </h1>
        <p className="text-xs sm:text-sm text-slate-500 mt-1">
          Export verified enterprise records in CSV format for departmental audit, finance reconciliation, and tax filings.
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {/* Employees Report */}
        <Card>
          <CardHeader>
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-xl bg-blue-50 text-blue-600 flex items-center justify-center">
                <Users className="w-5 h-5" />
              </div>
              <div>
                <CardTitle>Employee Roster & Directory</CardTitle>
                <CardDescription>Comprehensive personnel roster with job designations and joining dates.</CardDescription>
              </div>
            </div>
          </CardHeader>
          <CardContent className="text-xs text-slate-600">
            Includes all active, probation, and leave-status staff records accessible by your current role credentials.
          </CardContent>
          <CardFooter>
            <span className="text-xs font-mono text-slate-500">
              Format: CSV • {employeesData?.totalElements ?? 0} records
            </span>
            <Button
              variant="outline"
              size="sm"
              onClick={handleExportEmployees}
              isLoading={downloadingReport === 'employees'}
              leftIcon={<Download className="w-4 h-4" />}
            >
              Export CSV
            </Button>
          </CardFooter>
        </Card>

        {/* Onboarding Pipeline Report */}
        <Card>
          <CardHeader>
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center">
                <UserPlus className="w-5 h-5" />
              </div>
              <div>
                <CardTitle>Onboarding Pipeline Summary</CardTitle>
                <CardDescription>Candidate verification checkpoints and department provisioning status.</CardDescription>
              </div>
            </div>
          </CardHeader>
          <CardContent className="text-xs text-slate-600">
            Tracks candidate checklist completion percentages and departmental sign-offs.
          </CardContent>
          <CardFooter>
            <span className="text-xs font-mono text-slate-500">
              Format: CSV • {onboardingData?.totalElements ?? 0} records
            </span>
            <Button
              variant="outline"
              size="sm"
              onClick={handleExportOnboarding}
              isLoading={downloadingReport === 'onboarding'}
              leftIcon={<Download className="w-4 h-4" />}
            >
              Export CSV
            </Button>
          </CardFooter>
        </Card>

        {/* Payroll Summary Report */}
        <Card>
          <CardHeader>
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center">
                <CreditCard className="w-5 h-5" />
              </div>
              <div>
                <CardTitle>Payroll & Tax Disbursal Ledger</CardTitle>
                <CardDescription>Gross salaries, TDS withholdings, and net compensation disbursement ledger.</CardDescription>
              </div>
            </div>
          </CardHeader>
          <CardContent className="text-xs text-slate-600">
            Authorized compensation records for statutory filing, audit verification, and finance accounts.
          </CardContent>
          <CardFooter>
            <span className="text-xs font-mono text-slate-500">
              Format: CSV • {payrollData?.totalElements ?? 0} records
            </span>
            <Button
              variant="outline"
              size="sm"
              onClick={handleExportPayroll}
              isLoading={downloadingReport === 'payroll'}
              leftIcon={<Download className="w-4 h-4" />}
            >
              Export CSV
            </Button>
          </CardFooter>
        </Card>

        {/* IT Assets Report */}
        <Card>
          <CardHeader>
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-xl bg-purple-50 text-purple-600 flex items-center justify-center">
                <Laptop className="w-5 h-5" />
              </div>
              <div>
                <CardTitle>IT Hardware & Equipment Inventory</CardTitle>
                <CardDescription>Asset tag serial numbers, employee custody, warranty expirations, and status.</CardDescription>
              </div>
            </div>
          </CardHeader>
          <CardContent className="text-xs text-slate-600">
            Physical hardware audit sheet for IT asset managers and insurance compliance.
          </CardContent>
          <CardFooter>
            <span className="text-xs font-mono text-slate-500">
              Format: CSV • {assetsData?.totalElements ?? 0} records
            </span>
            <Button
              variant="outline"
              size="sm"
              onClick={handleExportAssets}
              isLoading={downloadingReport === 'assets'}
              leftIcon={<Download className="w-4 h-4" />}
            >
              Export CSV
            </Button>
          </CardFooter>
        </Card>
      </div>
    </div>
  );
};
