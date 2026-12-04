import React, { useState } from 'react';
import { Download, Building2, ShieldCheck } from 'lucide-react';
import { Modal } from '@/components/common/Modal';
import { Button } from '@/components/common/Button';
import { PayrollRecord } from '@/types/payroll.types';
import { payrollApi } from '@/services/api/payroll.api';
import { formatCurrency, formatPayrollPeriod } from '@/utils/formatters';
import { ApiError } from '@/types/common.types';
import { toast } from 'sonner';

export interface PayslipModalProps {
  isOpen: boolean;
  onClose: () => void;
  record: PayrollRecord | null;
}

export const PayslipModal: React.FC<PayslipModalProps> = ({ isOpen, onClose, record }) => {
  const [isDownloading, setIsDownloading] = useState(false);

  if (!record) return null;

  const handleDownload = async () => {
    setIsDownloading(true);
    try {
      const blob = await payrollApi.downloadPayslipPdf(record.id);
      const url = window.URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', `Payslip_${record.employeeCode}_${record.period}.pdf`);
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);
      window.URL.revokeObjectURL(url);
      toast.success('Payslip downloaded');
    } catch (err: unknown) {
      const apiErr = err as Partial<ApiError>;
      toast.error(apiErr.message || 'Failed to download payslip PDF from backend');
    } finally {
      setIsDownloading(false);
    }
  };

  return (
    <Modal isOpen={isOpen} onClose={onClose} size="lg" title="Salary Payslip Statement">
      <div className="space-y-6 text-slate-800">
        {/* Company and Pay Period Header */}
        <div className="flex items-center justify-between pb-4 border-b border-slate-200">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-lg bg-navy-900 text-white flex items-center justify-center">
              <Building2 className="w-5 h-5" />
            </div>
            <div>
              <h3 className="text-base font-bold text-slate-900">HCM Enterprise Corp Ltd.</h3>
              <p className="text-xs text-slate-500">Corporate Payroll Disbursement Document</p>
            </div>
          </div>
          <div className="text-right">
            <span className="text-xs font-semibold uppercase tracking-wider text-slate-500 block">
              Pay Period
            </span>
            <span className="text-sm font-bold text-slate-900">
              {formatPayrollPeriod(record.period)}
            </span>
          </div>
        </div>

        {/* Employee Summary Details */}
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-4 p-4 rounded-xl bg-slate-50 text-xs">
          <div>
            <span className="text-slate-500 block">Employee Code</span>
            <span className="font-mono font-semibold text-slate-900">{record.employeeCode}</span>
          </div>
          <div>
            <span className="text-slate-500 block">Employee Name</span>
            <span className="font-semibold text-slate-900">{record.employeeName}</span>
          </div>
          <div>
            <span className="text-slate-500 block">Department</span>
            <span className="font-semibold text-slate-900">{record.department}</span>
          </div>
          <div>
            <span className="text-slate-500 block">Designation</span>
            <span className="font-semibold text-slate-900">{record.designation}</span>
          </div>
        </div>

        {/* Breakdown Tables: Earnings & Deductions */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          {/* Earnings Column */}
          <div className="rounded-xl border border-slate-200 overflow-hidden">
            <div className="bg-emerald-50/70 px-4 py-2.5 border-b border-emerald-100 font-semibold text-xs text-emerald-900 uppercase tracking-wider">
              Earnings
            </div>
            <div className="divide-y divide-slate-100 text-xs">
              <div className="px-4 py-2.5 flex justify-between">
                <span className="text-slate-600">Basic Salary</span>
                <span className="font-mono font-semibold text-slate-900">{formatCurrency(record.basicSalary)}</span>
              </div>
              <div className="px-4 py-2.5 flex justify-between">
                <span className="text-slate-600">House Rent Allowance (HRA)</span>
                <span className="font-mono font-semibold text-slate-900">{formatCurrency(record.hra)}</span>
              </div>
              <div className="px-4 py-2.5 flex justify-between">
                <span className="text-slate-600">Special Allowance</span>
                <span className="font-mono font-semibold text-slate-900">{formatCurrency(record.specialAllowance)}</span>
              </div>
              <div className="px-4 py-2.5 flex justify-between">
                <span className="text-slate-600">Conveyance Allowance</span>
                <span className="font-mono font-semibold text-slate-900">{formatCurrency(record.conveyanceAllowance)}</span>
              </div>
              <div className="px-4 py-3 bg-slate-50 font-bold flex justify-between text-slate-900 border-t border-slate-200">
                <span>Total Gross Earnings</span>
                <span className="font-mono">{formatCurrency(record.grossSalary)}</span>
              </div>
            </div>
          </div>

          {/* Deductions Column */}
          <div className="rounded-xl border border-slate-200 overflow-hidden">
            <div className="bg-rose-50/70 px-4 py-2.5 border-b border-rose-100 font-semibold text-xs text-rose-900 uppercase tracking-wider">
              Deductions
            </div>
            <div className="divide-y divide-slate-100 text-xs">
              <div className="px-4 py-2.5 flex justify-between">
                <span className="text-slate-600">Provident Fund (PF)</span>
                <span className="font-mono font-semibold text-slate-900">{formatCurrency(record.providentFund)}</span>
              </div>
              <div className="px-4 py-2.5 flex justify-between">
                <span className="text-slate-600">Professional Tax (PT)</span>
                <span className="font-mono font-semibold text-slate-900">{formatCurrency(record.professionalTax)}</span>
              </div>
              <div className="px-4 py-2.5 flex justify-between">
                <span className="text-slate-600">Income Tax (TDS)</span>
                <span className="font-mono font-semibold text-slate-900">{formatCurrency(record.incomeTaxTds)}</span>
              </div>
              <div className="px-4 py-3 bg-slate-50 font-bold flex justify-between text-slate-900 border-t border-slate-200">
                <span>Total Deductions</span>
                <span className="font-mono">{formatCurrency(record.totalDeductions)}</span>
              </div>
            </div>
          </div>
        </div>

        {/* Net Salary Highlight Box */}
        <div className="p-4 rounded-xl bg-navy-950 text-white flex items-center justify-between shadow-xs">
          <div>
            <span className="text-xs text-slate-400 uppercase tracking-wider block font-semibold">
              Net Payable Take-Home Salary
            </span>
            <span className="text-xs text-slate-300">
              Disbursed to account {record.bankAccountMasked || '••••••••'}
            </span>
          </div>
          <div className="text-right">
            <span className="text-2xl font-bold font-mono text-emerald-400">
              {formatCurrency(record.netSalary)}
            </span>
          </div>
        </div>

        {/* Modal Footer Actions */}
        <div className="flex items-center justify-between pt-4 border-t border-slate-100">
          <div className="flex items-center gap-1.5 text-xs text-slate-500">
            <ShieldCheck className="w-4 h-4 text-emerald-600" />
            <span>Cryptographically Verified Payroll Record</span>
          </div>
          <div className="flex items-center gap-2">
            <Button variant="outline" size="sm" onClick={onClose}>
              Close
            </Button>
            <Button
              variant="primary"
              size="sm"
              onClick={handleDownload}
              isLoading={isDownloading}
              leftIcon={<Download className="w-4 h-4" />}
            >
              Download PDF Payslip
            </Button>
          </div>
        </div>
      </div>
    </Modal>
  );
};
