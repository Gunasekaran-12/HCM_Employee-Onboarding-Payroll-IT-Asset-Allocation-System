import React, { useState } from 'react';
import {
  AlertOctagon,
  Calculator,
  CheckCircle2,
  ShieldAlert,
  TrendingUp,
} from 'lucide-react';
import {
  useAcknowledgeVarianceAlert,
  usePayrollIntelligenceOverview,
  useSimulatePayroll,
} from '@/hooks/useEnterprise';
import { useEmployees } from '@/hooks/useEmployees';
import { useAuth } from '@/features/auth/AuthContext';
import { FINANCE_ROLES } from '@/constants';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/common/Card';
import { Badge } from '@/components/common/Badge';
import { Button } from '@/components/common/Button';
import { InputField } from '@/components/forms/InputField';
import { SelectField } from '@/components/forms/SelectField';
import { ErrorBanner } from '@/components/feedback/ErrorBanner';
import { LoadingSpinner } from '@/components/feedback/LoadingSpinner';
import { formatCurrency, formatDate } from '@/utils/formatters';

export const PayrollIntelligencePage: React.FC = () => {
  const { hasAnyRole } = useAuth();
  const canSimulateOrAck = hasAnyRole(FINANCE_ROLES);
  const { data, isLoading, error, refetch } = usePayrollIntelligenceOverview();
  const { data: employeesData } = useEmployees({ size: 50 });
  const simulateMutation = useSimulatePayroll();
  const acknowledgeMutation = useAcknowledgeVarianceAlert();

  const [employeeId, setEmployeeId] = useState('');
  const [proposedBasic, setProposedBasic] = useState('70000');
  const [proposedHra, setProposedHra] = useState('35000');
  const [proposedAllowances, setProposedAllowances] = useState('25000');
  const [proposedBonus, setProposedBonus] = useState('15000');
  const [proposedPf, setProposedPf] = useState('8400');
  const [proposedPt, setProposedPt] = useState('200');
  const [proposedTds, setProposedTds] = useState('14500');

  if (isLoading) {
    return (
      <div className="min-h-[50vh] flex items-center justify-center">
        <LoadingSpinner size="lg" message="Loading Payroll Intelligence Engine..." />
      </div>
    );
  }

  const employees = employeesData?.content || [];
  const activeEmployeeId = employeeId || employees[0]?.id || '';

  const handleSimulate = (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeEmployeeId) return;
    simulateMutation.mutate({
      employeeId: activeEmployeeId,
      basePeriod: new Date().toISOString().slice(0, 7),
      proposedBasic: Number(proposedBasic) || 0,
      proposedHra: Number(proposedHra) || 0,
      proposedAllowances: Number(proposedAllowances) || 0,
      proposedBonus: Number(proposedBonus) || 0,
      proposedPf: Number(proposedPf) || 0,
      proposedPt: Number(proposedPt) || 0,
      proposedTds: Number(proposedTds) || 0,
    });
  };

  return (
    <div className="space-y-6">
      <div className="pb-2 border-b border-slate-200">
        <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
          Payroll Intelligence & What-If Simulation
        </h1>
        <p className="text-xs sm:text-sm text-slate-500 mt-1">
          Deterministic variance anomaly detection (&gt;=15% swing or &gt;40% deduction guardrail) and pre-approval simulations.
        </p>
      </div>

      {error && <ErrorBanner error={error} title="Failed to load Payroll Intelligence" onRetry={() => refetch()} />}

      {data && (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <Card>
              <CardContent className="p-5 flex items-center justify-between">
                <div>
                  <p className="text-xs uppercase font-semibold text-slate-500">Pending Finance Review</p>
                  <p className="text-2xl font-bold text-amber-700 mt-1">{data.unacknowledgedAlerts}</p>
                </div>
                <ShieldAlert className="w-6 h-6 text-amber-600" />
              </CardContent>
            </Card>
            <Card>
              <CardContent className="p-5 flex items-center justify-between">
                <div>
                  <p className="text-xs uppercase font-semibold text-slate-500">Critical Anomalies (&gt;=30%)</p>
                  <p className="text-2xl font-bold text-rose-700 mt-1">{data.criticalAlerts}</p>
                </div>
                <AlertOctagon className="w-6 h-6 text-rose-600" />
              </CardContent>
            </Card>
            <Card>
              <CardContent className="p-5 flex items-center justify-between">
                <div>
                  <p className="text-xs uppercase font-semibold text-slate-500">Simulations Logged</p>
                  <p className="text-2xl font-bold text-slate-900 mt-1">{data.simulationsRun}</p>
                </div>
                <Calculator className="w-6 h-6 text-brand-600" />
              </CardContent>
            </Card>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-5 gap-6">
            {canSimulateOrAck && (
              <Card className="lg:col-span-2">
                <CardHeader>
                  <div>
                    <CardTitle>What-If Compensation Simulator</CardTitle>
                    <CardDescription>Preview net pay impact before modifying payroll ledger (advisory only)</CardDescription>
                  </div>
                </CardHeader>
                <CardContent className="p-5">
                  <form onSubmit={handleSimulate} className="space-y-3">
                    <SelectField
                      label="Target Employee"
                      value={activeEmployeeId}
                      onChange={(e) => setEmployeeId(e.target.value)}
                      options={employees.map((emp) => ({
                        value: emp.id,
                        label: `${emp.employeeCode} — ${emp.firstName} ${emp.lastName}`,
                      }))}
                    />
                    <div className="grid grid-cols-2 gap-3">
                      <InputField label="Basic (INR)" type="number" value={proposedBasic} onChange={(e) => setProposedBasic(e.target.value)} />
                      <InputField label="HRA (INR)" type="number" value={proposedHra} onChange={(e) => setProposedHra(e.target.value)} />
                      <InputField label="Allowances (INR)" type="number" value={proposedAllowances} onChange={(e) => setProposedAllowances(e.target.value)} />
                      <InputField label="Bonus (INR)" type="number" value={proposedBonus} onChange={(e) => setProposedBonus(e.target.value)} />
                      <InputField label="PF (INR)" type="number" value={proposedPf} onChange={(e) => setProposedPf(e.target.value)} />
                      <InputField label="Prof Tax (INR)" type="number" value={proposedPt} onChange={(e) => setProposedPt(e.target.value)} />
                    </div>
                    <InputField label="Income Tax / TDS (INR)" type="number" value={proposedTds} onChange={(e) => setProposedTds(e.target.value)} />
                    <Button
                      type="submit"
                      variant="primary"
                      className="w-full"
                      isLoading={simulateMutation.isPending}
                      leftIcon={<TrendingUp className="w-4 h-4" />}
                    >
                      Run Before/After Simulation
                    </Button>
                  </form>
                </CardContent>
              </Card>
            )}

            <Card className={canSimulateOrAck ? 'lg:col-span-3' : 'lg:col-span-5'}>
              <CardHeader>
                <div>
                  <CardTitle>Recent Compensation Simulations</CardTitle>
                  <CardDescription>Non-committal audit trail of modeled compensation changes</CardDescription>
                </div>
              </CardHeader>
              <CardContent className="p-4 space-y-3">
                {data.recentSimulations.length === 0 ? (
                  <p className="text-xs text-slate-500 text-center py-6">No simulations executed yet.</p>
                ) : (
                  data.recentSimulations.map((sim) => (
                    <div key={sim.id} className="p-4 rounded-xl border border-slate-200 bg-slate-50/50 space-y-2">
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <div>
                          <span className="text-sm font-semibold text-slate-900">{sim.employeeName}</span>
                          <span className="text-xs font-mono text-slate-500 ml-2">{sim.employeeCode}</span>
                        </div>
                        <Badge variant={sim.requiresFinanceReview ? 'warning' : 'success'}>
                          Variance {sim.variancePercent > 0 ? `+${sim.variancePercent}%` : `${sim.variancePercent}%`}
                        </Badge>
                      </div>
                      <div className="grid grid-cols-3 gap-2 text-xs bg-white p-2.5 rounded-lg border border-slate-100">
                        <div>
                          <span className="text-slate-400 block">Current Net</span>
                          <strong className="text-slate-800">{formatCurrency(sim.currentNet)}</strong>
                        </div>
                        <div>
                          <span className="text-slate-400 block">Simulated Net</span>
                          <strong className="text-brand-700">{formatCurrency(sim.simulatedNet)}</strong>
                        </div>
                        <div>
                          <span className="text-slate-400 block">Delta</span>
                          <strong className={sim.deltaNet >= 0 ? 'text-emerald-700' : 'text-rose-700'}>
                            {sim.deltaNet >= 0 ? '+' : ''}{formatCurrency(sim.deltaNet)}
                          </strong>
                        </div>
                      </div>
                      <p className="text-xs text-slate-600">{sim.explanation}</p>
                    </div>
                  ))
                )}
              </CardContent>
            </Card>
          </div>

          <Card>
            <CardHeader>
              <div>
                <CardTitle>Explainable Payroll Variance Alerts</CardTitle>
                <CardDescription>Flagged discrepancies require explicit Finance human acknowledgment (zero auto-approval)</CardDescription>
              </div>
            </CardHeader>
            <CardContent className="p-0 overflow-x-auto">
              <table className="w-full text-left border-collapse text-xs sm:text-sm">
                <thead className="bg-slate-50 border-b border-slate-200 text-slate-500 uppercase text-[11px]">
                  <tr>
                    <th className="py-3 px-4">Employee</th>
                    <th className="py-3 px-4">Period</th>
                    <th className="py-3 px-4">Alert Type</th>
                    <th className="py-3 px-4">Previous → New</th>
                    <th className="py-3 px-4">Variance</th>
                    <th className="py-3 px-4">Explanation</th>
                    <th className="py-3 px-4 text-right">Finance Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.alerts.map((alert) => (
                    <tr key={alert.id} className="hover:bg-slate-50/70">
                      <td className="py-3 px-4">
                        <div className="font-medium text-slate-900">{alert.employeeName}</div>
                        <div className="text-xs text-slate-500 font-mono">{alert.employeeCode}</div>
                      </td>
                      <td className="py-3 px-4 font-mono text-xs">{alert.period}</td>
                      <td className="py-3 px-4">
                        <Badge variant={alert.severity === 'CRITICAL' ? 'danger' : 'warning'}>{alert.alertType}</Badge>
                      </td>
                      <td className="py-3 px-4 font-mono text-xs">
                        {formatCurrency(alert.previousAmount)} → {formatCurrency(alert.newAmount)}
                      </td>
                      <td className="py-3 px-4 font-semibold text-rose-700">{alert.variancePercent}%</td>
                      <td className="py-3 px-4 text-xs text-slate-600 max-w-md">{alert.explanation}</td>
                      <td className="py-3 px-4 text-right">
                        {alert.acknowledged ? (
                          <Badge variant="success" className="inline-flex items-center gap-1">
                            <CheckCircle2 className="w-3.5 h-3.5" />
                            Reviewed ({formatDate(alert.createdAt)})
                          </Badge>
                        ) : canSimulateOrAck ? (
                          <Button
                            size="sm"
                            variant="outline"
                            isLoading={acknowledgeMutation.isPending}
                            onClick={() => acknowledgeMutation.mutate(alert.id)}
                          >
                            Acknowledge Review
                          </Button>
                        ) : (
                          <Badge variant="warning">Pending Finance Review</Badge>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </CardContent>
          </Card>
        </>
      )}
    </div>
  );
};
