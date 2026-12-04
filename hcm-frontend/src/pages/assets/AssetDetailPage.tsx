import React, { useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  Laptop,
  ShieldCheck,
  History,
  ArrowLeft,
  UserPlus,
  RotateCcw,
  Wrench,
  CheckCircle2,
} from 'lucide-react';
import { useAuth } from '@/features/auth/AuthContext';
import {
  useAsset,
  useAssetMaintenance,
  useRecordAssetMaintenance,
  useCompleteAssetMaintenance,
} from '@/hooks/useAssets';
import { IT_ROLES } from '@/constants';
import { Button } from '@/components/common/Button';
import { Badge } from '@/components/common/Badge';
import { Card, CardHeader, CardTitle, CardContent } from '@/components/common/Card';
import { Breadcrumbs } from '@/components/common/Breadcrumbs';
import { ErrorBanner } from '@/components/feedback/ErrorBanner';
import { LoadingSpinner } from '@/components/feedback/LoadingSpinner';
import { Modal } from '@/components/common/Modal';
import { InputField } from '@/components/forms/InputField';
import { AllocateAssetModal } from '@/features/assets/AllocateAssetModal';
import { ReturnAssetModal } from '@/features/assets/ReturnAssetModal';
import { formatCurrency, formatDate, formatEnum } from '@/utils/formatters';

export const AssetDetailPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { hasAnyRole } = useAuth();
  const isItTeam = hasAnyRole(IT_ROLES);

  const [isAllocateModalOpen, setIsAllocateModalOpen] = useState(false);
  const [isReturnModalOpen, setIsReturnModalOpen] = useState(false);
  const [isMaintModalOpen, setIsMaintModalOpen] = useState(false);
  const [issueDescription, setIssueDescription] = useState('');
  const [vendorName, setVendorName] = useState('');
  const [maintCost, setMaintCost] = useState('0');

  const { data: asset, isLoading, error, refetch } = useAsset(id);
  const { data: maintenanceLogs = [] } = useAssetMaintenance(isItTeam ? id : undefined);
  const recordMaintMutation = useRecordAssetMaintenance(id);
  const completeMaintMutation = useCompleteAssetMaintenance();

  if (isLoading) {
    return (
      <div className="min-h-[50vh] flex items-center justify-center">
        <LoadingSpinner size="lg" message="Loading asset details..." />
      </div>
    );
  }

  if (error || !asset) {
    return (
      <div className="space-y-4">
        <Breadcrumbs items={[{ label: 'IT Assets', path: '/assets' }, { label: 'Details' }]} />
        <ErrorBanner
          error={error || new Error('Asset record could not be found.')}
          title="Asset Not Found"
          onRetry={() => refetch()}
        />
        <Button variant="outline" size="sm" onClick={() => navigate('/assets')} leftIcon={<ArrowLeft className="w-4 h-4" />}>
          Back to Inventory
        </Button>
      </div>
    );
  }

  const handleLogMaintenance = async (e: React.FormEvent) => {
    e.preventDefault();
    await recordMaintMutation.mutateAsync({
      issueDescription,
      vendorName: vendorName || undefined,
      maintenanceCost: Number(maintCost || 0),
    });
    setIssueDescription('');
    setVendorName('');
    setMaintCost('0');
    setIsMaintModalOpen(false);
  };

  return (
    <div className="space-y-6">
      <Breadcrumbs
        items={[
          { label: 'IT Assets', path: '/assets' },
          { label: `${asset.name} (${asset.assetTag})` },
        ]}
      />

      <Card>
        <CardContent className="p-6">
          <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-6">
            <div className="flex items-center gap-5">
              <div className="w-16 h-16 rounded-2xl bg-purple-900 text-white flex items-center justify-center text-xl font-bold shrink-0 shadow-md">
                <Laptop className="w-8 h-8" />
              </div>
              <div className="space-y-1">
                <div className="flex items-center gap-3">
                  <h1 className="text-xl sm:text-2xl font-bold text-slate-900">{asset.name}</h1>
                  <Badge variant={asset.status === 'AVAILABLE' ? 'success' : asset.status === 'ALLOCATED' ? 'brand' : 'warning'}>
                    {asset.status}
                  </Badge>
                </div>
                <div className="flex flex-wrap items-center gap-4 text-xs text-slate-500 font-medium">
                  <span className="font-mono text-slate-800 bg-slate-100 px-2 py-0.5 rounded">{asset.assetTag}</span>
                  <span>SN: <strong className="font-mono text-slate-700">{asset.serialNumber}</strong></span>
                  <span>•</span>
                  <span>{formatEnum(asset.type)}</span>
                  <span>•</span>
                  <span>{asset.model}</span>
                </div>
              </div>
            </div>

            {isItTeam && (
              <div className="flex flex-wrap items-center gap-2">
                {asset.status === 'AVAILABLE' && (
                  <>
                    <Button variant="primary" size="sm" onClick={() => setIsAllocateModalOpen(true)} leftIcon={<UserPlus className="w-4 h-4" />}>
                      Allocate Equipment
                    </Button>
                    <Button variant="outline" size="sm" onClick={() => setIsMaintModalOpen(true)} leftIcon={<Wrench className="w-4 h-4" />}>
                      Log Maintenance
                    </Button>
                  </>
                )}
                {asset.status === 'ALLOCATED' && (
                  <Button variant="outline" size="sm" onClick={() => setIsReturnModalOpen(true)} leftIcon={<RotateCcw className="w-4 h-4" />}>
                    Process Return
                  </Button>
                )}
              </div>
            )}
          </div>
        </CardContent>
      </Card>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <Card>
          <CardHeader><CardTitle>Technical & Warranty Specifications</CardTitle></CardHeader>
          <CardContent className="p-6 space-y-4 text-xs sm:text-sm">
            <div className="flex items-center justify-between py-2 border-b border-slate-100">
              <span className="text-slate-500">Hardware Model</span>
              <span className="font-medium text-slate-900">{asset.model}</span>
            </div>
            <div className="flex items-center justify-between py-2 border-b border-slate-100">
              <span className="text-slate-500">Physical Condition</span>
              <span className="font-medium text-slate-900">{formatEnum(asset.condition)}</span>
            </div>
            <div className="flex items-center justify-between py-2 border-b border-slate-100">
              <span className="text-slate-500">Purchase Cost</span>
              <span className="font-mono font-medium text-slate-900">{asset.purchaseCost ? formatCurrency(asset.purchaseCost) : '—'}</span>
            </div>
            <div className="flex items-center justify-between py-2 border-b border-slate-100">
              <span className="text-slate-500">Warranty Expiration</span>
              <span className="font-medium text-slate-900">{formatDate(asset.warrantyExpiry)}</span>
            </div>
            <div className="pt-2">
              <span className="text-slate-500 block mb-1">Configuration Specifications:</span>
              <p className="text-xs text-slate-700 bg-slate-50 p-3 rounded-lg border border-slate-200 leading-relaxed">
                {asset.specifications}
              </p>
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader><CardTitle>Current Custody Status</CardTitle></CardHeader>
          <CardContent className="p-6 space-y-4 text-xs sm:text-sm">
            {asset.status === 'ALLOCATED' ? (
              <div className="p-4 rounded-xl bg-blue-50 border border-blue-200">
                <span className="text-xs font-semibold text-blue-900 block uppercase tracking-wider">Assigned Custodian</span>
                <h4 className="text-base font-bold text-blue-950 mt-1">{asset.allocatedEmployeeName}</h4>
                <p className="text-xs text-blue-700 mt-1">Allocated on {formatDate(asset.allocatedDate)}</p>
              </div>
            ) : (
              <div className="p-6 text-center text-slate-500 bg-slate-50 rounded-xl border border-dashed border-slate-200">
                <ShieldCheck className="w-8 h-8 text-emerald-500 mx-auto mb-2" />
                <p className="font-semibold text-slate-800">{formatEnum(asset.status)}</p>
                <p className="text-xs text-slate-500 mt-0.5">{asset.location || 'HQ IT Inventory'}</p>
              </div>
            )}
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader>
          <div className="flex items-center gap-2">
            <History className="w-4 h-4 text-slate-600" />
            <CardTitle>Historical Allocation Audit Trail</CardTitle>
          </div>
        </CardHeader>
        <CardContent className="p-6">
          {!asset.history || asset.history.length === 0 ? (
            <p className="text-xs text-slate-500">No previous allocation history recorded for this asset.</p>
          ) : (
            <div className="divide-y divide-slate-100">
              {asset.history.map((hist) => (
                <div key={hist.id} className="py-3 flex items-center justify-between text-xs sm:text-sm">
                  <div>
                    <span className="font-semibold text-slate-900">{hist.employeeName}</span>
                    <p className="text-xs text-slate-500 mt-0.5">
                      Allocated {formatDate(hist.allocatedDate)} • Returned {hist.returnedDate ? formatDate(hist.returnedDate) : 'Presently Held'}
                    </p>
                    {hist.notes && <p className="text-xs text-slate-400 mt-0.5 italic">"{hist.notes}"</p>}
                  </div>
                  {hist.returnCondition && <Badge variant="slate">{hist.returnCondition}</Badge>}
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>

      {isItTeam && (
        <Card>
          <CardHeader>
            <div className="flex items-center gap-2">
              <Wrench className="w-4 h-4 text-amber-600" />
              <CardTitle>Maintenance & Repair Log</CardTitle>
            </div>
          </CardHeader>
          <CardContent className="p-6">
            {maintenanceLogs.length === 0 ? (
              <p className="text-xs text-slate-500">No maintenance tickets logged for this hardware item.</p>
            ) : (
              <div className="divide-y divide-slate-100">
                {maintenanceLogs.map((m) => (
                  <div key={m.id} className="py-3 flex items-center justify-between gap-4 text-xs sm:text-sm">
                    <div>
                      <p className="font-semibold text-slate-900">{m.issueDescription}</p>
                      <p className="text-xs text-slate-500 mt-0.5">
                        Vendor: {m.vendorName || 'Internal IT'} • Cost: {formatCurrency(m.maintenanceCost)} • Started {formatDate(m.startedAt)}
                      </p>
                    </div>
                    <div className="flex items-center gap-2">
                      <Badge variant={m.status === 'COMPLETED' ? 'success' : 'warning'}>{m.status}</Badge>
                      {m.status === 'IN_PROGRESS' && (
                        <Button
                          variant="outline"
                          size="sm"
                          onClick={() => completeMaintMutation.mutate({ maintenanceId: m.id, resolvedCondition: 'GOOD' })}
                          leftIcon={<CheckCircle2 className="w-3.5 h-3.5" />}
                        >
                          Complete
                        </Button>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      )}

      <AllocateAssetModal isOpen={isAllocateModalOpen} onClose={() => setIsAllocateModalOpen(false)} asset={asset} />
      <ReturnAssetModal isOpen={isReturnModalOpen} onClose={() => setIsReturnModalOpen(false)} asset={asset} />

      <Modal isOpen={isMaintModalOpen} onClose={() => setIsMaintModalOpen(false)} title="Log Asset Maintenance Ticket">
        <form onSubmit={handleLogMaintenance} className="space-y-4 text-left">
          <InputField label="Issue Description" required value={issueDescription} onChange={(e) => setIssueDescription(e.target.value)} />
          <InputField label="Service Vendor" placeholder="e.g. Apple Authorized Care" value={vendorName} onChange={(e) => setVendorName(e.target.value)} />
          <InputField label="Estimated Cost (INR)" type="number" min="0" value={maintCost} onChange={(e) => setMaintCost(e.target.value)} />
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setIsMaintModalOpen(false)}>Cancel</Button>
            <Button type="submit" variant="primary" isLoading={recordMaintMutation.isPending}>Open Ticket</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
};
