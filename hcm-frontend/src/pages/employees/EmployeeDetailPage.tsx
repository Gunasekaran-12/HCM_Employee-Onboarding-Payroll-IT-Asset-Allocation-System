import React, { useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  Mail,
  Phone,
  Calendar,
  Building,
  Briefcase,
  CreditCard,
  Edit,
  ArrowLeft,
  Laptop,
  FileCheck2,
  Upload,
  Download,
  History,
  Check,
  X,
  ArrowRightLeft,
  LogOut,
  Sparkles,
} from 'lucide-react';
import { useAuth } from '@/features/auth/AuthContext';
import {
  useEmployee,
  useEmployeeDocuments,
  useEmployeeHistory,
  useUploadEmployeeDocument,
  useVerifyEmployeeDocument,
} from '@/hooks/useEmployees';
import {
  useApproveTransfer,
  useCompleteExit,
  useCreateTransfer,
  useEmployeeExits,
  useEmployeeRecommendations,
  useEmployeeSkills,
  useEmployeeTransfers,
  useInitiateExit,
  useResolveExitRecovery,
} from '@/hooks/useEnterprise';
import { useAssets } from '@/hooks/useAssets';
import { DEPARTMENTS, HR_ROLES, IT_ROLES } from '@/constants';
import { employeeApi } from '@/services/api/employee.api';
import { Button } from '@/components/common/Button';
import { Badge } from '@/components/common/Badge';
import { Card, CardHeader, CardTitle, CardContent } from '@/components/common/Card';
import { Breadcrumbs } from '@/components/common/Breadcrumbs';
import { ErrorBanner } from '@/components/feedback/ErrorBanner';
import { LoadingSpinner } from '@/components/feedback/LoadingSpinner';
import { InputField } from '@/components/forms/InputField';
import { SelectField } from '@/components/forms/SelectField';
import { EmployeeFormModal } from '@/features/employees/EmployeeFormModal';
import { formatDate, formatEnum } from '@/utils/formatters';
import { toast } from 'sonner';

export const EmployeeDetailPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { hasAnyRole } = useAuth();
  const canEditEmployee = hasAnyRole(HR_ROLES);
  const canViewAllAssets = hasAnyRole(IT_ROLES);

  const [isEditModalOpen, setIsEditModalOpen] = useState(false);
  const [docType, setDocType] = useState('IDENTITY');
  const [selectedFile, setSelectedFile] = useState<File | null>(null);

  const { data: employee, isLoading, error, refetch } = useEmployee(id);
  const { data: allocatedAssetsData } = useAssets({}, canViewAllAssets);
  const { data: documents = [] } = useEmployeeDocuments(id);
  const { data: historyEntries = [] } = useEmployeeHistory(id);

  const uploadDocMutation = useUploadEmployeeDocument(id);
  const verifyDocMutation = useVerifyEmployeeDocument(id);

  const { data: transfers = [] } = useEmployeeTransfers(id);
  const { data: exits = [] } = useEmployeeExits(id);
  const { data: empSkills = [] } = useEmployeeSkills(id);
  const { data: skillRecs = [] } = useEmployeeRecommendations(id);

  const createTransferMutation = useCreateTransfer(id);
  const approveTransferMutation = useApproveTransfer();
  const initiateExitMutation = useInitiateExit(id);
  const resolveRecoveryMutation = useResolveExitRecovery();
  const completeExitMutation = useCompleteExit();

  const [transferType, setTransferType] = useState('PROMOTION');
  const [targetDept, setTargetDept] = useState('ENGINEERING');
  const [targetDesig, setTargetDesig] = useState('Senior Software Engineer');
  const [transferReason, setTransferReason] = useState('');

  const [exitType, setExitType] = useState('RESIGNATION');
  const [lastWorkingDay, setLastWorkingDay] = useState(
    new Date(Date.now() + 14 * 86400000).toISOString().slice(0, 10)
  );
  const [exitReason, setExitReason] = useState('');

  if (isLoading) {
    return (
      <div className="min-h-[50vh] flex items-center justify-center">
        <LoadingSpinner size="lg" message="Loading employee record..." />
      </div>
    );
  }

  if (error || !employee) {
    return (
      <div className="space-y-4">
        <Breadcrumbs items={[{ label: 'Employees', path: '/employees' }, { label: 'Details' }]} />
        <ErrorBanner
          error={error || new Error('Employee record could not be found.')}
          title="Employee Not Found"
          onRetry={() => refetch()}
        />
        <Button variant="outline" size="sm" onClick={() => navigate('/employees')} leftIcon={<ArrowLeft className="w-4 h-4" />}>
          Back to Directory
        </Button>
      </div>
    );
  }

  const assignedAssets = (allocatedAssetsData?.content || []).filter(
    (asset) => asset.allocatedEmployeeId === employee.id
  );

  const handleUploadDoc = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedFile) return;
    await uploadDocMutation.mutateAsync({ documentType: docType, file: selectedFile });
    setSelectedFile(null);
  };

  const handleDownloadDoc = async (docId: string, fileName: string) => {
    try {
      const blob = await employeeApi.downloadDocument(docId);
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', fileName);
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);
      URL.revokeObjectURL(url);
    } catch {
      toast.error('Failed to download document');
    }
  };

  return (
    <div className="space-y-6">
      <Breadcrumbs
        items={[
          { label: 'Employees', path: '/employees' },
          { label: `${employee.firstName} ${employee.lastName}` },
        ]}
      />

      <Card>
        <CardContent className="p-6">
          <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-6">
            <div className="flex items-center gap-5">
              <div className="w-16 h-16 rounded-2xl bg-navy-900 text-white flex items-center justify-center text-xl font-bold shrink-0 shadow-md">
                {employee.firstName.charAt(0)}
                {employee.lastName.charAt(0)}
              </div>
              <div className="space-y-1">
                <div className="flex items-center gap-3">
                  <h1 className="text-xl sm:text-2xl font-bold text-slate-900">
                    {employee.firstName} {employee.lastName}
                  </h1>
                  <Badge variant={employee.status === 'ACTIVE' ? 'success' : 'warning'}>
                    {employee.status}
                  </Badge>
                </div>
                <div className="flex flex-wrap items-center gap-4 text-xs text-slate-500 font-medium">
                  <span className="font-mono text-slate-700 bg-slate-100 px-2 py-0.5 rounded">
                    {employee.employeeCode}
                  </span>
                  <span className="flex items-center gap-1">
                    <Briefcase className="w-3.5 h-3.5 text-slate-400" />
                    {employee.designation}
                  </span>
                  <span className="flex items-center gap-1">
                    <Building className="w-3.5 h-3.5 text-slate-400" />
                    {formatEnum(employee.department)}
                  </span>
                </div>
              </div>
            </div>

            {canEditEmployee && (
              <Button variant="outline" size="sm" onClick={() => setIsEditModalOpen(true)} leftIcon={<Edit className="w-4 h-4" />}>
                Edit Profile
              </Button>
            )}
          </div>
        </CardContent>
      </Card>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <Card>
          <CardHeader><CardTitle>Employment & Contact Information</CardTitle></CardHeader>
          <CardContent className="p-6 space-y-4 text-xs sm:text-sm">
            <div className="flex items-center justify-between py-2 border-b border-slate-100">
              <span className="text-slate-500 flex items-center gap-2"><Mail className="w-4 h-4 text-slate-400" /> Work Email</span>
              <span className="font-medium text-slate-900 font-mono">{employee.email}</span>
            </div>
            <div className="flex items-center justify-between py-2 border-b border-slate-100">
              <span className="text-slate-500 flex items-center gap-2"><Phone className="w-4 h-4 text-slate-400" /> Phone Number</span>
              <span className="font-medium text-slate-900">{employee.phone || '—'}</span>
            </div>
            <div className="flex items-center justify-between py-2 border-b border-slate-100">
              <span className="text-slate-500 flex items-center gap-2"><Calendar className="w-4 h-4 text-slate-400" /> Date of Joining</span>
              <span className="font-medium text-slate-900">{formatDate(employee.joiningDate)}</span>
            </div>
            <div className="flex items-center justify-between py-2 border-b border-slate-100">
              <span className="text-slate-500 flex items-center gap-2"><Briefcase className="w-4 h-4 text-slate-400" /> Employment Type</span>
              <span className="font-medium text-slate-900">{formatEnum(employee.employmentType)}</span>
            </div>
            <div className="flex items-center justify-between py-2">
              <span className="text-slate-500">Reporting Manager</span>
              <span className="font-medium text-slate-900">{employee.reportingManagerName || 'Executive Leadership'}</span>
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader><CardTitle>Financial & Masked Compliance Details</CardTitle></CardHeader>
          <CardContent className="p-6 space-y-4 text-xs sm:text-sm">
            <div className="flex items-center justify-between py-2 border-b border-slate-100">
              <span className="text-slate-500 flex items-center gap-2"><CreditCard className="w-4 h-4 text-slate-400" /> PAN (Masked)</span>
              <span className="font-mono font-medium text-slate-900">{employee.panNumber || '—'}</span>
            </div>
            <div className="flex items-center justify-between py-2 border-b border-slate-100">
              <span className="text-slate-500">Bank Account (Masked)</span>
              <span className="font-mono font-medium text-slate-900">{employee.bankAccountNumber || '—'}</span>
            </div>
            <div className="flex items-center justify-between py-2 border-b border-slate-100">
              <span className="text-slate-500">Bank Name</span>
              <span className="font-medium text-slate-900">{employee.bankName || '—'}</span>
            </div>
            <div className="flex items-center justify-between py-2">
              <span className="text-slate-500">IFSC Code</span>
              <span className="font-mono font-medium text-slate-900">{employee.bankIfsc || '—'}</span>
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Document Management & Verification */}
      <Card>
        <CardHeader>
          <div className="flex items-center gap-2">
            <FileCheck2 className="w-4 h-4 text-brand-600" />
            <CardTitle>Documents & Compliance Verification</CardTitle>
          </div>
        </CardHeader>
        <CardContent className="p-6 space-y-5">
          <form onSubmit={handleUploadDoc} className="flex flex-col sm:flex-row gap-3 items-end p-4 rounded-xl bg-slate-50 border border-slate-200">
            <div className="w-full sm:w-48">
              <SelectField
                label="Document Type"
                value={docType}
                onChange={(e) => setDocType(e.target.value)}
                options={[
                  { value: 'IDENTITY', label: 'Identity (PAN/Aadhaar)' },
                  { value: 'EDUCATION', label: 'Education Transcript' },
                  { value: 'ADDRESS', label: 'Address Proof' },
                  { value: 'BANK_PROOF', label: 'Bank Proof' },
                  { value: 'CONTRACT', label: 'Signed Agreement' },
                ]}
              />
            </div>
            <div className="flex-1 w-full text-left">
              <label className="block text-xs font-semibold text-slate-700 mb-1.5">File (PDF, PNG, JPG • Max 5MB)</label>
              <input
                type="file"
                accept=".pdf,.png,.jpg,.jpeg"
                onChange={(e) => setSelectedFile(e.target.files?.[0] || null)}
                className="block w-full text-xs text-slate-600 file:mr-3 file:py-1.5 file:px-3 file:rounded-lg file:border file:border-slate-300 file:bg-white file:text-xs file:font-semibold hover:file:bg-slate-100"
              />
            </div>
            <Button type="submit" variant="primary" size="sm" disabled={!selectedFile} isLoading={uploadDocMutation.isPending} leftIcon={<Upload className="w-3.5 h-3.5" />}>
              Upload
            </Button>
          </form>

          {documents.length === 0 ? (
            <p className="text-xs text-slate-500">No verification documents uploaded yet.</p>
          ) : (
            <div className="divide-y divide-slate-100">
              {documents.map((doc) => (
                <div key={doc.id} className="py-3 flex flex-col sm:flex-row sm:items-center justify-between gap-3 text-xs sm:text-sm">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-semibold text-slate-900">{doc.fileName}</span>
                      <Badge variant="slate">{doc.documentType}</Badge>
                      <Badge variant={doc.verificationStatus === 'VERIFIED' ? 'success' : doc.verificationStatus === 'REJECTED' ? 'danger' : 'warning'}>
                        {doc.verificationStatus}
                      </Badge>
                    </div>
                    <p className="text-xs text-slate-500 mt-0.5">Uploaded {formatDate(doc.uploadedAt)}</p>
                  </div>
                  <div className="flex items-center gap-2">
                    <Button variant="ghost" size="sm" onClick={() => handleDownloadDoc(doc.id, doc.fileName)} leftIcon={<Download className="w-3.5 h-3.5" />}>
                      Download
                    </Button>
                    {canEditEmployee && doc.verificationStatus === 'PENDING' && (
                      <>
                        <Button
                          variant="outline"
                          size="sm"
                          onClick={() => verifyDocMutation.mutate({ documentId: doc.id, verificationStatus: 'VERIFIED' })}
                          leftIcon={<Check className="w-3.5 h-3.5 text-emerald-600" />}
                        >
                          Verify
                        </Button>
                        <Button
                          variant="outline"
                          size="sm"
                          onClick={() => verifyDocMutation.mutate({ documentId: doc.id, verificationStatus: 'REJECTED' })}
                          leftIcon={<X className="w-3.5 h-3.5 text-rose-600" />}
                        >
                          Reject
                        </Button>
                      </>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <Card>
          <CardHeader>
            <div className="flex items-center gap-2">
              <Laptop className="w-4 h-4 text-brand-600" />
              <CardTitle>Assigned IT Assets</CardTitle>
            </div>
          </CardHeader>
          <CardContent className="p-6">
            {assignedAssets.length === 0 ? (
              <p className="text-xs text-slate-500">No IT hardware currently allocated to this employee.</p>
            ) : (
              <div className="divide-y divide-slate-100">
                {assignedAssets.map((asset) => (
                  <div key={asset.id} className="py-3 flex items-center justify-between text-xs sm:text-sm">
                    <div>
                      <span className="font-semibold text-slate-900">{asset.name}</span>
                      <span className="text-slate-400 ml-2 font-mono text-xs">({asset.assetTag})</span>
                      <p className="text-xs text-slate-500 mt-0.5">{asset.model}</p>
                    </div>
                    <Badge variant="brand">{asset.condition}</Badge>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <div className="flex items-center gap-2">
              <History className="w-4 h-4 text-slate-600" />
              <CardTitle>Employee Lifecycle History</CardTitle>
            </div>
          </CardHeader>
          <CardContent className="p-6">
            {historyEntries.length === 0 ? (
              <p className="text-xs text-slate-500">No lifecycle updates recorded yet.</p>
            ) : (
              <div className="divide-y divide-slate-100">
                {historyEntries.map((h) => (
                  <div key={h.id} className="py-2.5 text-xs">
                    <div className="flex justify-between">
                      <span className="font-semibold text-slate-900">{h.eventType}</span>
                      <span className="text-slate-400 font-mono">{formatDate(h.changedAt)}</span>
                    </div>
                    <p className="text-slate-600 mt-0.5">
                      {h.previousValue ? `${h.previousValue} → ` : ''}{h.newValue} {h.remarks ? `(${h.remarks})` : ''}
                    </p>
                    <p className="text-[11px] text-slate-400">By {h.changedBy}</p>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <Card>
          <CardHeader>
            <div className="flex items-center gap-2">
              <ArrowRightLeft className="w-4 h-4 text-brand-600" />
              <CardTitle>Transfers &amp; Promotions</CardTitle>
            </div>
          </CardHeader>
          <CardContent className="p-6 space-y-4">
            {canEditEmployee && employee.status !== 'TERMINATED' && (
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  if (!transferReason.trim()) {
                    toast.error('Please enter a transfer/promotion justification.');
                    return;
                  }
                  createTransferMutation.mutate(
                    {
                      changeType: transferType,
                      targetDepartment: targetDept,
                      targetDesignation: targetDesig,
                      reason: transferReason,
                      approveImmediately: false,
                    },
                    { onSuccess: () => setTransferReason('') }
                  );
                }}
                className="space-y-3 p-3.5 rounded-lg bg-slate-50 border border-slate-200"
              >
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                  <SelectField
                    label="Mobility Type"
                    value={transferType}
                    onChange={(e) => setTransferType(e.target.value)}
                    options={[
                      { value: 'PROMOTION', label: 'Promotion' },
                      { value: 'TRANSFER', label: 'Department Transfer' },
                      { value: 'TRANSFER_AND_PROMOTION', label: 'Transfer + Promotion' },
                    ]}
                  />
                  <SelectField
                    label="Target Department"
                    value={targetDept}
                    onChange={(e) => setTargetDept(e.target.value)}
                    options={DEPARTMENTS.map((d) => ({ value: d.value, label: d.label }))}
                  />
                </div>
                <InputField
                  label="Target Designation"
                  value={targetDesig}
                  onChange={(e) => setTargetDesig(e.target.value)}
                />
                <InputField
                  label="Reason / Appraisal Reference"
                  placeholder="Annual promotion / org realignment"
                  value={transferReason}
                  onChange={(e) => setTransferReason(e.target.value)}
                />
                <Button type="submit" size="sm" variant="primary" isLoading={createTransferMutation.isPending}>
                  Submit Mobility Request
                </Button>
              </form>
            )}

            {transfers.length === 0 ? (
              <p className="text-xs text-slate-500">No transfers or promotions recorded.</p>
            ) : (
              <div className="divide-y divide-slate-100">
                {transfers.map((tr) => (
                  <div key={tr.id} className="py-2.5 flex items-start justify-between gap-2 text-xs">
                    <div>
                      <span className="font-semibold text-slate-900">{tr.changeType}</span>
                      <p className="text-slate-600 mt-0.5">
                        {tr.fromDepartment} ({tr.fromDesignation}) → {tr.toDepartment} ({tr.toDesignation})
                      </p>
                      <p className="text-[11px] text-slate-400">
                        Effective {formatDate(tr.effectiveDate)} • {tr.reason}
                      </p>
                    </div>
                    <div className="flex items-center gap-2">
                      <Badge variant={tr.status === 'COMPLETED' ? 'success' : 'warning'}>{tr.status}</Badge>
                      {canEditEmployee && tr.status === 'PENDING' && (
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={() => approveTransferMutation.mutate(tr.id)}
                        >
                          Approve
                        </Button>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <div className="flex items-center gap-2">
              <LogOut className="w-4 h-4 text-rose-600" />
              <CardTitle>Asset-Gated Exit &amp; Separation Clearance</CardTitle>
            </div>
          </CardHeader>
          <CardContent className="p-6 space-y-4">
            {canEditEmployee && employee.status !== 'TERMINATED' && exits.every((ex) => ex.status === 'COMPLETED') && (
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  if (!exitReason.trim()) {
                    toast.error('Please enter an exit reason.');
                    return;
                  }
                  initiateExitMutation.mutate(
                    { exitType, lastWorkingDay, reason: exitReason },
                    { onSuccess: () => setExitReason('') }
                  );
                }}
                className="space-y-3 p-3.5 rounded-lg bg-rose-50/40 border border-rose-200/70"
              >
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                  <SelectField
                    label="Separation Type"
                    value={exitType}
                    onChange={(e) => setExitType(e.target.value)}
                    options={[
                      { value: 'RESIGNATION', label: 'Resignation' },
                      { value: 'TERMINATION', label: 'Termination' },
                      { value: 'RETIREMENT', label: 'Retirement' },
                      { value: 'CONTRACT_END', label: 'Contract End' },
                    ]}
                  />
                  <InputField
                    label="Last Working Day"
                    type="date"
                    value={lastWorkingDay}
                    onChange={(e) => setLastWorkingDay(e.target.value)}
                  />
                </div>
                <InputField
                  label="Separation Reason"
                  placeholder="Document exit reason and asset recovery requirement"
                  value={exitReason}
                  onChange={(e) => setExitReason(e.target.value)}
                />
                <Button type="submit" size="sm" variant="danger" isLoading={initiateExitMutation.isPending}>
                  Initiate Exit Workflow
                </Button>
              </form>
            )}

            {exits.length === 0 ? (
              <p className="text-xs text-slate-500">No separation workflow initiated.</p>
            ) : (
              <div className="space-y-3">
                {exits.map((ex) => (
                  <div key={ex.id} className="p-3 rounded-lg border border-slate-200 text-xs space-y-2">
                    <div className="flex items-center justify-between">
                      <span className="font-semibold text-slate-900">
                        {ex.exitType} (LWD {formatDate(ex.lastWorkingDay)})
                      </span>
                      <Badge variant={ex.assetClearanceStatus === 'CLEARED' ? 'success' : 'danger'}>
                        {ex.assetClearanceStatus}
                      </Badge>
                    </div>
                    {ex.assetRecoveries.map((rec) => (
                      <div key={rec.id} className="flex items-center justify-between bg-slate-50 px-2.5 py-1.5 rounded">
                        <span>{rec.assetName} ({rec.assetTag})</span>
                        <div className="flex items-center gap-2">
                          <Badge variant={rec.recoveryStatus === 'RETURNED' ? 'success' : 'warning'} size="sm">
                            {rec.recoveryStatus}
                          </Badge>
                          {(canViewAllAssets || canEditEmployee) && rec.recoveryStatus === 'PENDING_RETURN' && (
                            <Button
                              size="sm"
                              variant="outline"
                              onClick={() =>
                                resolveRecoveryMutation.mutate({
                                  exitId: ex.id,
                                  assetId: rec.assetId,
                                  recoveryStatus: 'RETURNED',
                                  returnCondition: 'GOOD',
                                })
                              }
                            >
                              Return
                            </Button>
                          )}
                        </div>
                      </div>
                    ))}
                    {canEditEmployee && ex.status !== 'COMPLETED' && (
                      <Button
                        size="sm"
                        variant="primary"
                        onClick={() => completeExitMutation.mutate({ exitId: ex.id })}
                      >
                        Finalize Exit Clearance
                      </Button>
                    )}
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader>
          <div className="flex items-center gap-2">
            <Sparkles className="w-4 h-4 text-brand-600" />
            <CardTitle>Workforce Skills &amp; Advisory Career Pathways</CardTitle>
          </div>
        </CardHeader>
        <CardContent className="p-6 space-y-4">
          <div className="flex flex-wrap gap-2">
            {empSkills.length === 0 ? (
              <span className="text-xs text-slate-500">No skills assessed yet.</span>
            ) : (
              empSkills.map((sk) => (
                <Badge key={sk.id} variant="brand">
                  {sk.skillName} • {sk.proficiencyLevel} ({sk.yearsExperience} yrs)
                </Badge>
              ))
            )}
          </div>
          {skillRecs.length > 0 && (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3 pt-2">
              {skillRecs.slice(0, 2).map((rec) => (
                <div key={rec.opportunityId} className="p-3 rounded-lg border border-slate-200 bg-slate-50/60 text-xs">
                  <div className="flex justify-between font-semibold text-slate-900">
                    <span>{rec.title}</span>
                    <span className="text-brand-700">{rec.matchScorePercent}% Fit</span>
                  </div>
                  <p className="text-slate-600 mt-1">{rec.learningPathSummary}</p>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>

      <EmployeeFormModal isOpen={isEditModalOpen} onClose={() => setIsEditModalOpen(false)} employeeToEdit={employee} />
    </div>
  );
};
