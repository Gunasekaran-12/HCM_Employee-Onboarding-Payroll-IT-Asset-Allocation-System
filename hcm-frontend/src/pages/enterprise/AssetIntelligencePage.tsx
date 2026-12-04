import React, { useState } from 'react';
import {
  AlertTriangle,
  Laptop,
  RefreshCw,
  ShieldCheck,
  TrendingDown,
  Wrench,
} from 'lucide-react';
import {
  useAllExits,
  useAssetIntelligenceOverview,
  useCompleteExit,
  useRecalculateAssetDepreciation,
  useResolveExitRecovery,
} from '@/hooks/useEnterprise';
import { useAuth } from '@/features/auth/AuthContext';
import { HR_ROLES, IT_ROLES } from '@/constants';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/common/Card';
import { Badge } from '@/components/common/Badge';
import { Button } from '@/components/common/Button';
import { ErrorBanner } from '@/components/feedback/ErrorBanner';
import { LoadingSpinner } from '@/components/feedback/LoadingSpinner';
import { formatCurrency, formatDate } from '@/utils/formatters';

export const AssetIntelligencePage: React.FC = () => {
  const { hasAnyRole } = useAuth();
  const canRecalc = hasAnyRole([...IT_ROLES, 'FINANCE_ADMIN']);
  const canResolveAssets = hasAnyRole([...IT_ROLES, ...HR_ROLES]);
  const canCompleteExit = hasAnyRole(HR_ROLES);

  const { data, isLoading, error, refetch } = useAssetIntelligenceOverview();
  const { data: exits = [] } = useAllExits();
  const depMutation = useRecalculateAssetDepreciation();
  const resolveRecoveryMutation = useResolveExitRecovery();
  const completeExitMutation = useCompleteExit();

  const [exceptionReasons, setExceptionReasons] = useState<Record<string, string>>({});

  if (isLoading) {
    return (
      <div className="min-h-[50vh] flex items-center justify-center">
        <LoadingSpinner size="lg" message="Loading Asset Lifecycle Intelligence..." />
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="pb-2 border-b border-slate-200">
        <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
          IT Asset Lifecycle Intelligence & Exit Recovery
        </h1>
        <p className="text-xs sm:text-sm text-slate-500 mt-1">
          Straight-line book depreciation, warranty expiration telemetry, repair TCO analytics, and asset-gated offboarding.
        </p>
      </div>

      {error && <ErrorBanner error={error} title="Failed to load Asset Intelligence" onRetry={() => refetch()} />}

      {data && (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
            <Card>
              <CardContent className="p-4">
                <p className="text-[11px] uppercase font-semibold text-slate-500">Purchase Value</p>
                <p className="text-xl font-bold text-slate-900 mt-1">{formatCurrency(data.totalPurchaseValue)}</p>
              </CardContent>
            </Card>
            <Card>
              <CardContent className="p-4">
                <p className="text-[11px] uppercase font-semibold text-slate-500">Net Book Value</p>
                <div className="flex items-center justify-between mt-1">
                  <p className="text-xl font-bold text-emerald-700">{formatCurrency(data.totalCurrentBookValue)}</p>
                  <TrendingDown className="w-5 h-5 text-emerald-600" />
                </div>
              </CardContent>
            </Card>
            <Card>
              <CardContent className="p-4">
                <p className="text-[11px] uppercase font-semibold text-slate-500">Repair TCO Spend</p>
                <div className="flex items-center justify-between mt-1">
                  <p className="text-xl font-bold text-slate-900">{formatCurrency(data.totalMaintenanceSpend)}</p>
                  <Wrench className="w-5 h-5 text-slate-500" />
                </div>
              </CardContent>
            </Card>
            <Card>
              <CardContent className="p-4">
                <p className="text-[11px] uppercase font-semibold text-slate-500">Warranty Alerts (&lt;60d)</p>
                <div className="flex items-center justify-between mt-1">
                  <p className="text-xl font-bold text-amber-700">{data.warrantyExpiringOrExpiredCount}</p>
                  <AlertTriangle className="w-5 h-5 text-amber-600" />
                </div>
              </CardContent>
            </Card>
            <Card>
              <CardContent className="p-4">
                <p className="text-[11px] uppercase font-semibold text-slate-500">Pending Exit Assets</p>
                <div className="flex items-center justify-between mt-1">
                  <p className="text-xl font-bold text-rose-700">{data.pendingExitRecoveriesCount}</p>
                  <Laptop className="w-5 h-5 text-rose-600" />
                </div>
              </CardContent>
            </Card>
          </div>

          <Card>
            <CardHeader>
              <div>
                <CardTitle>Asset Depreciation & Total Cost of Ownership Ledger</CardTitle>
                <CardDescription>Monthly straight-line depreciation and maintenance overhead per asset</CardDescription>
              </div>
            </CardHeader>
            <CardContent className="p-0 overflow-x-auto">
              <table className="w-full text-left border-collapse text-xs sm:text-sm">
                <thead className="bg-slate-50 border-b border-slate-200 text-slate-500 uppercase text-[11px]">
                  <tr>
                    <th className="py-3 px-4">Asset</th>
                    <th className="py-3 px-4">Custodian</th>
                    <th className="py-3 px-4">Book Value / Purchase</th>
                    <th className="py-3 px-4">Repair TCO</th>
                    <th className="py-3 px-4">Warranty</th>
                    <th className="py-3 px-4">Lifecycle Advisory</th>
                    <th className="py-3 px-4 text-right">Sync</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.assets.map((item) => (
                    <tr key={item.assetId} className="hover:bg-slate-50/70">
                      <td className="py-3 px-4">
                        <div className="font-semibold text-slate-900">{item.name}</div>
                        <div className="text-xs font-mono text-slate-500">{item.assetTag} • {item.status}</div>
                      </td>
                      <td className="py-3 px-4 text-slate-600">{item.assignedEmployeeName || 'IT Inventory'}</td>
                      <td className="py-3 px-4 font-mono text-xs">
                        <strong className="text-slate-900">{formatCurrency(item.currentBookValue)}</strong>
                        <span className="text-slate-400"> / {formatCurrency(item.purchaseCost)}</span>
                        <div className="text-[11px] text-slate-500">-{formatCurrency(item.monthlyDepreciation)}/mo</div>
                      </td>
                      <td className="py-3 px-4 font-mono text-xs">
                        {formatCurrency(item.totalCostOfOwnership)}
                        <div className="text-[11px] text-slate-500">{item.maintenanceCount} repairs ({formatCurrency(item.totalRepairCost)})</div>
                      </td>
                      <td className="py-3 px-4">
                        <Badge
                          variant={
                            item.warrantyAlertState === 'EXPIRED'
                              ? 'danger'
                              : item.warrantyAlertState === 'EXPIRING_SOON'
                              ? 'warning'
                              : item.warrantyAlertState === 'HEALTHY'
                              ? 'success'
                              : 'slate'
                          }
                        >
                          {item.warrantyAlertState}
                        </Badge>
                        {item.warrantyExpiry && (
                          <div className="text-[11px] text-slate-500 mt-0.5">{formatDate(item.warrantyExpiry)}</div>
                        )}
                      </td>
                      <td className="py-3 px-4 text-xs text-slate-600 max-w-xs">{item.replacementAdvice}</td>
                      <td className="py-3 px-4 text-right">
                        {canRecalc && (
                          <Button
                            size="sm"
                            variant="outline"
                            isLoading={depMutation.isPending}
                            onClick={() =>
                              depMutation.mutate({
                                assetId: item.assetId,
                                usefulLifeMonths: 36,
                                salvageValue: 0,
                              })
                            }
                            leftIcon={<RefreshCw className="w-3.5 h-3.5" />}
                          >
                            Recalc
                          </Button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <div>
                <CardTitle>Asset-Gated Employee Exit Clearance Queue</CardTitle>
                <CardDescription>
                  Exits cannot finalize while allocated hardware remains unreturned unless an authorized exception is documented.
                </CardDescription>
              </div>
            </CardHeader>
            <CardContent className="p-4 space-y-4">
              {exits.length === 0 ? (
                <p className="text-xs text-slate-500 text-center py-6">No pending or historical asset-gated exits.</p>
              ) : (
                exits.map((exit) => (
                  <div key={exit.id} className="p-4 rounded-xl border border-slate-200 bg-slate-50/40 space-y-3">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div>
                        <h4 className="text-sm font-semibold text-slate-900">
                          {exit.employeeName} ({exit.employeeCode}) — {exit.exitType}
                        </h4>
                        <p className="text-xs text-slate-500">
                          LWD: {formatDate(exit.lastWorkingDay)} • Reason: {exit.reason}
                        </p>
                      </div>
                      <div className="flex items-center gap-2">
                        <Badge
                          variant={
                            exit.assetClearanceStatus === 'CLEARED' || exit.assetClearanceStatus === 'EXCEPTION_APPROVED'
                              ? 'success'
                              : 'danger'
                          }
                        >
                          Clearance: {exit.assetClearanceStatus}
                        </Badge>
                        <Badge variant="slate">{exit.status}</Badge>
                      </div>
                    </div>

                    {exit.assetRecoveries.length > 0 && (
                      <div className="bg-white rounded-lg border border-slate-200 divide-y divide-slate-100">
                        {exit.assetRecoveries.map((rec) => (
                          <div key={rec.id} className="p-3 flex flex-wrap items-center justify-between gap-3 text-xs">
                            <div>
                              <span className="font-semibold text-slate-900">{rec.assetName}</span>{' '}
                              <span className="font-mono text-slate-500">({rec.assetTag})</span>
                              {rec.conditionNotes && <p className="text-slate-500 mt-0.5">{rec.conditionNotes}</p>}
                            </div>
                            <div className="flex items-center gap-2">
                              <Badge variant={rec.recoveryStatus === 'RETURNED' ? 'success' : 'warning'}>
                                {rec.recoveryStatus}
                              </Badge>
                              {canResolveAssets && rec.recoveryStatus === 'PENDING_RETURN' && (
                                <Button
                                  size="sm"
                                  variant="outline"
                                  onClick={() =>
                                    resolveRecoveryMutation.mutate({
                                      exitId: exit.id,
                                      assetId: rec.assetId,
                                      recoveryStatus: 'RETURNED',
                                      returnCondition: 'GOOD',
                                      conditionNotes: 'Verified returned to IT inventory',
                                    })
                                  }
                                >
                                  Mark Returned
                                </Button>
                              )}
                            </div>
                          </div>
                        ))}
                      </div>
                    )}

                    {canCompleteExit && exit.status !== 'COMPLETED' && (
                      <div className="flex flex-col sm:flex-row gap-2 pt-2 border-t border-slate-200">
                        <input
                          type="text"
                          placeholder="Optional executive clearance exception reason (only if asset lost/retained)"
                          value={exceptionReasons[exit.id] || ''}
                          onChange={(e) => setExceptionReasons((prev) => ({ ...prev, [exit.id]: e.target.value }))}
                          className="flex-1 rounded-lg border border-slate-300 px-3 py-1.5 text-xs focus:outline-none focus:ring-2 focus:ring-brand-500"
                        />
                        <Button
                          size="sm"
                          variant="primary"
                          isLoading={completeExitMutation.isPending}
                          onClick={() =>
                            completeExitMutation.mutate({
                              exitId: exit.id,
                              clearanceExceptionReason: exceptionReasons[exit.id] || undefined,
                            })
                          }
                          leftIcon={<ShieldCheck className="w-4 h-4" />}
                        >
                          Finalize Separation
                        </Button>
                      </div>
                    )}
                  </div>
                ))
              )}
            </CardContent>
          </Card>
        </>
      )}
    </div>
  );
};
