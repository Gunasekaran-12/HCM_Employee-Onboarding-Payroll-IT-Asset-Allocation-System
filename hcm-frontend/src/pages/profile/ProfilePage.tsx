import React, { useState } from 'react';
import {
  Mail,
  Building,
  Briefcase,
  Shield,
  Laptop,
  CreditCard,
  FileText,
  Edit,
} from 'lucide-react';
import { useAuth } from '@/features/auth/AuthContext';
import { useProfile, useUpdateProfile } from '@/hooks/useProfile';
import { useAssets } from '@/hooks/useAssets';
import { usePayrollRecords } from '@/hooks/usePayroll';
import { Card, CardHeader, CardTitle, CardContent } from '@/components/common/Card';
import { Button } from '@/components/common/Button';
import { Badge } from '@/components/common/Badge';
import { Modal } from '@/components/common/Modal';
import { InputField } from '@/components/forms/InputField';
import { PayslipModal } from '@/features/payroll/PayslipModal';
import { PayrollRecord } from '@/types/payroll.types';
import { formatCurrency, formatPayrollPeriod, formatEnum } from '@/utils/formatters';

export const ProfilePage: React.FC = () => {
  const { user } = useAuth();
  const { data: profile } = useProfile();
  const updateProfileMutation = useUpdateProfile();

  // Queries for the current user's allocated assets and payroll
  const { data: assetsData } = useAssets();
  const { data: payrollData } = usePayrollRecords({ employeeId: profile?.employeeId || user?.id });

  const [isEditModalOpen, setIsEditModalOpen] = useState(false);
  const [phone, setPhone] = useState(profile?.phone || '');
  const [selectedRecordForPayslip, setSelectedRecordForPayslip] = useState<PayrollRecord | null>(null);

  const displayUser = profile || user;

  // Assigned assets returned directly by /profile or filtered by employeeId
  const myAssets = profile?.allocatedAssets && profile.allocatedAssets.length > 0
    ? profile.allocatedAssets
    : (assetsData?.content || []).filter((asset) => asset.allocatedEmployeeId === profile?.employeeId);

  const handleUpdateContact = async (e: React.FormEvent) => {
    e.preventDefault();
    await updateProfileMutation.mutateAsync({ phone });
    setIsEditModalOpen(false);
  };

  return (
    <div className="space-y-6">
      <div className="pb-2 border-b border-slate-200">
        <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
          Personnel Self-Service & Profile
        </h1>
        <p className="text-xs sm:text-sm text-slate-500 mt-1">
          Review your personal records, access assigned equipment, and retrieve monthly compensation statements.
        </p>
      </div>

      {/* User Header Profile Card */}
      <Card>
        <CardContent className="p-6">
          <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-6">
            <div className="flex items-center gap-5">
              <div className="w-16 h-16 rounded-2xl bg-navy-900 text-white flex items-center justify-center text-xl font-bold shrink-0 shadow-md">
                {displayUser?.firstName?.charAt(0)}
                {displayUser?.lastName?.charAt(0)}
              </div>
              <div className="space-y-1">
                <div className="flex items-center gap-3">
                  <h2 className="text-xl font-bold text-slate-900">
                    {displayUser?.firstName} {displayUser?.lastName}
                  </h2>
                  <Badge variant="brand">{displayUser?.role}</Badge>
                </div>
                <div className="flex flex-wrap items-center gap-4 text-xs text-slate-500 font-medium">
                  <span className="flex items-center gap-1">
                    <Mail className="w-3.5 h-3.5 text-slate-400" />
                    {displayUser?.email}
                  </span>
                  {displayUser?.department && (
                    <span className="flex items-center gap-1">
                      <Building className="w-3.5 h-3.5 text-slate-400" />
                      {formatEnum(displayUser.department)}
                    </span>
                  )}
                  {displayUser?.designation && (
                    <span className="flex items-center gap-1">
                      <Briefcase className="w-3.5 h-3.5 text-slate-400" />
                      {displayUser.designation}
                    </span>
                  )}
                </div>
              </div>
            </div>

            <Button
              variant="outline"
              size="sm"
              onClick={() => {
                setPhone(displayUser?.phone || '');
                setIsEditModalOpen(true);
              }}
              leftIcon={<Edit className="w-4 h-4" />}
            >
              Update Contact
            </Button>
          </div>
        </CardContent>
      </Card>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {/* Employment & Organization Details */}
        <Card>
          <CardHeader>
            <div className="flex items-center gap-2">
              <Briefcase className="w-4 h-4 text-brand-600" />
              <CardTitle>Organization Particulars</CardTitle>
            </div>
          </CardHeader>
          <CardContent className="p-6 space-y-4 text-xs sm:text-sm">
            <div className="flex items-center justify-between py-2 border-b border-slate-100">
              <span className="text-slate-500">Corporate Email</span>
              <span className="font-mono font-medium text-slate-900">{displayUser?.email}</span>
            </div>
            <div className="flex items-center justify-between py-2 border-b border-slate-100">
              <span className="text-slate-500">Phone Number</span>
              <span className="font-medium text-slate-900">{displayUser?.phone || '—'}</span>
            </div>
            <div className="flex items-center justify-between py-2 border-b border-slate-100">
              <span className="text-slate-500">Department</span>
              <span className="font-medium text-slate-900">{displayUser?.department ? formatEnum(displayUser.department) : '—'}</span>
            </div>
            <div className="flex items-center justify-between py-2 border-b border-slate-100">
              <span className="text-slate-500">Designation</span>
              <span className="font-medium text-slate-900">{displayUser?.designation || '—'}</span>
            </div>
            <div className="flex items-center justify-between py-2">
              <span className="text-slate-500">System Role</span>
              <span className="font-mono font-semibold text-slate-800">{displayUser?.role}</span>
            </div>
          </CardContent>
        </Card>

        {/* Security & Access State */}
        <Card>
          <CardHeader>
            <div className="flex items-center gap-2">
              <Shield className="w-4 h-4 text-emerald-600" />
              <CardTitle>Account Status & Security</CardTitle>
            </div>
          </CardHeader>
          <CardContent className="p-6 space-y-4 text-xs sm:text-sm">
            <div className="p-3 bg-emerald-50 rounded-lg border border-emerald-200 flex items-center justify-between">
              <div>
                <span className="font-semibold text-emerald-900 block">Account Status</span>
                <span className="text-xs text-emerald-700">Active Directory Verified</span>
              </div>
              <Badge variant="success">Active</Badge>
            </div>
            <div className="flex items-center justify-between py-2 border-b border-slate-100">
              <span className="text-slate-500">Authentication Scheme</span>
              <span className="font-mono font-medium text-slate-800">JWT Bearer Header</span>
            </div>
            <div className="flex items-center justify-between py-2">
              <span className="text-slate-500">Session Privacy</span>
              <span className="text-slate-700">Encrypted Enterprise Channel</span>
            </div>
          </CardContent>
        </Card>
      </div>

      {/* My Assigned Hardware Equipment */}
      <Card>
        <CardHeader>
          <div className="flex items-center gap-2">
            <Laptop className="w-4 h-4 text-purple-600" />
            <CardTitle>My Allocated IT Hardware & Software</CardTitle>
          </div>
        </CardHeader>
        <CardContent className="p-6">
          {myAssets.length === 0 ? (
            <p className="text-xs text-slate-500">
              No hardware devices currently in your custody. If you require equipment, contact IT Support.
            </p>
          ) : (
            <div className="divide-y divide-slate-100">
              {myAssets.map((asset) => (
                <div key={asset.id} className="py-3 flex items-center justify-between text-xs sm:text-sm">
                  <div>
                    <span className="font-semibold text-slate-900">{asset.name}</span>
                    <span className="text-slate-400 ml-2 font-mono text-xs">({asset.assetTag})</span>
                    <p className="text-xs text-slate-500 mt-0.5">{asset.model} • {asset.specifications}</p>
                  </div>
                  <Badge variant="brand">{asset.condition}</Badge>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>

      {/* My Compensation Payslips */}
      <Card>
        <CardHeader>
          <div className="flex items-center gap-2">
            <CreditCard className="w-4 h-4 text-emerald-600" />
            <CardTitle>My Monthly Payslips</CardTitle>
          </div>
        </CardHeader>
        <CardContent className="p-6">
          {(!payrollData?.content || payrollData.content.length === 0) ? (
            <p className="text-xs text-slate-500">
              No compensation records available for your profile yet.
            </p>
          ) : (
            <div className="divide-y divide-slate-100">
              {payrollData.content.map((rec) => (
                <div key={rec.id} className="py-3 flex items-center justify-between text-xs sm:text-sm">
                  <div>
                    <span className="font-semibold text-slate-900">{formatPayrollPeriod(rec.period)}</span>
                    <p className="text-xs text-slate-500 mt-0.5">
                      Net Pay: <strong className="font-mono text-emerald-600">{formatCurrency(rec.netSalary)}</strong>
                    </p>
                  </div>
                  <Button
                    variant="outline"
                    size="sm"
                    onClick={() => setSelectedRecordForPayslip(rec)}
                    leftIcon={<FileText className="w-3.5 h-3.5" />}
                  >
                    View Payslip
                  </Button>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>

      {/* Edit Contact Modal */}
      <Modal
        isOpen={isEditModalOpen}
        onClose={() => setIsEditModalOpen(false)}
        title="Update Contact Information"
        size="sm"
      >
        <form onSubmit={handleUpdateContact} className="space-y-4">
          <InputField
            label="Phone Number"
            placeholder="+91 98765 43210"
            value={phone}
            onChange={(e) => setPhone(e.target.value)}
          />
          <div className="flex items-center justify-end gap-3 pt-3 border-t border-slate-100">
            <Button variant="outline" onClick={() => setIsEditModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" variant="primary" isLoading={updateProfileMutation.isPending}>
              Save Details
            </Button>
          </div>
        </form>
      </Modal>

      {/* Payslip Modal */}
      <PayslipModal
        isOpen={Boolean(selectedRecordForPayslip)}
        onClose={() => setSelectedRecordForPayslip(null)}
        record={selectedRecordForPayslip}
      />
    </div>
  );
};
