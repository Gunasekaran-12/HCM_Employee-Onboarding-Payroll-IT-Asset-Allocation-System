import React from 'react';
import { Link } from 'react-router-dom';
import {
  Users,
  UserPlus,
  CreditCard,
  Laptop,
  AlertCircle,
  Clock,
  Activity,
  ShieldCheck,
  TrendingDown,
} from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
  AreaChart,
  Area,
  PieChart,
  Pie,
  Cell,
} from 'recharts';
import { useAuth } from '@/features/auth/AuthContext';
import { useDashboardStats } from '@/hooks/useDashboard';
import {
  useAssetIntelligenceOverview,
  useComplianceSummary,
  useLifecycleOverview,
  usePayrollIntelligenceOverview,
} from '@/hooks/useEnterprise';
import { FINANCE_ROLES, HR_ROLES, IT_ROLES } from '@/constants';
import { Card, CardHeader, CardTitle, CardContent } from '@/components/common/Card';
import { ErrorBanner } from '@/components/feedback/ErrorBanner';
import { CardSkeleton } from '@/components/feedback/LoadingSkeleton';
import { formatCurrency, formatDate } from '@/utils/formatters';

const ASSET_CHART_COLORS = ['#10b981', '#0284c7', '#f59e0b', '#ef4444', '#64748b'];

export const DashboardPage: React.FC = () => {
  const { user, hasAnyRole } = useAuth();
  const { data: stats, isLoading, error, refetch } = useDashboardStats();
  const canSeeLifecycle = hasAnyRole([...HR_ROLES, ...IT_ROLES, ...FINANCE_ROLES]);
  const canSeePayrollInt = hasAnyRole([...FINANCE_ROLES, 'HR_ADMIN']);
  const canSeeAssetInt = hasAnyRole([...IT_ROLES, 'FINANCE_ADMIN', 'HR_ADMIN']);
  const canSeeCompliance = hasAnyRole(['SUPER_ADMIN', 'HR_ADMIN', 'FINANCE_ADMIN', 'IT_ADMIN']);

  const { data: lifecycle } = useLifecycleOverview(canSeeLifecycle);
  const { data: payrollInt } = usePayrollIntelligenceOverview(canSeePayrollInt);
  const { data: assetInt } = useAssetIntelligenceOverview(canSeeAssetInt);
  const { data: compliance } = useComplianceSummary(canSeeCompliance);

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 pb-2 border-b border-slate-200">
        <div>
          <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
            Executive Overview
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Welcome back, {user?.firstName} {user?.lastName}. Live operational metrics from HCM backend.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <span className="text-xs text-slate-500 bg-white px-3 py-1.5 rounded-lg border border-slate-200 shadow-2xs font-medium">
            System Role: <strong className="text-slate-800">{user?.role}</strong>
          </span>
        </div>
      </div>

      {error && (
        <ErrorBanner
          error={error}
          title="Backend Analytics Service Offline"
          onRetry={() => refetch()}
        />
      )}

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 sm:gap-6">
        {isLoading ? (
          <>
            <CardSkeleton />
            <CardSkeleton />
            <CardSkeleton />
            <CardSkeleton />
          </>
        ) : stats ? (
          <>
            <Card>
              <CardContent className="p-5">
                <div className="flex items-center justify-between">
                  <div>
                    <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                      Active Employees
                    </p>
                    <h3 className="text-2xl font-bold text-slate-900 mt-1">
                      {stats.activeEmployees.toLocaleString()}
                    </h3>
                    <p className="text-[11px] text-slate-500 mt-1">
                      Out of {stats.totalEmployees} total • {stats.onLeaveEmployees ?? 0} on leave
                    </p>
                  </div>
                  <div className="w-10 h-10 rounded-xl bg-blue-50 text-blue-600 flex items-center justify-center">
                    <Users className="w-5 h-5" />
                  </div>
                </div>
              </CardContent>
            </Card>

            <Card>
              <CardContent className="p-5">
                <div className="flex items-center justify-between">
                  <div>
                    <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                      Pending Onboarding
                    </p>
                    <h3 className="text-2xl font-bold text-slate-900 mt-1">
                      {stats.pendingOnboardingCount}
                    </h3>
                    <p className="text-[11px] text-amber-600 font-medium mt-1">
                      {stats.completedOnboardingCount ?? 0} completed • {stats.pendingApprovalsCount} approvals pending
                    </p>
                  </div>
                  <div className="w-10 h-10 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center">
                    <UserPlus className="w-5 h-5" />
                  </div>
                </div>
              </CardContent>
            </Card>

            <Card>
              <CardContent className="p-5">
                <div className="flex items-center justify-between">
                  <div>
                    <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                      Current Payroll Total
                    </p>
                    <h3 className="text-2xl font-bold text-slate-900 mt-1">
                      {formatCurrency(stats.currentMonthPayrollTotal)}
                    </h3>
                    <p className="text-[11px] text-slate-500 mt-1">
                      {stats.pendingPayrollApprovalsCount ?? 0} payroll approvals pending
                    </p>
                  </div>
                  <div className="w-10 h-10 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center">
                    <CreditCard className="w-5 h-5" />
                  </div>
                </div>
              </CardContent>
            </Card>

            <Card>
              <CardContent className="p-5">
                <div className="flex items-center justify-between">
                  <div>
                    <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                      IT Assets Allocated
                    </p>
                    <h3 className="text-2xl font-bold text-slate-900 mt-1">
                      {stats.allocatedAssetsCount}
                    </h3>
                    <p className="text-[11px] text-slate-500 mt-1">
                      {stats.availableAssetsCount} available of {stats.totalAssetsCount ?? (stats.availableAssetsCount + stats.allocatedAssetsCount)}
                    </p>
                  </div>
                  <div className="w-10 h-10 rounded-xl bg-purple-50 text-purple-600 flex items-center justify-center">
                    <Laptop className="w-5 h-5" />
                  </div>
                </div>
              </CardContent>
            </Card>
          </>
        ) : (
          <div className="col-span-full bg-white rounded-xl border border-slate-200 p-8 text-center text-slate-500">
            <AlertCircle className="w-8 h-8 text-slate-400 mx-auto mb-2" />
            <h4 className="text-sm font-semibold text-slate-800">Dashboard Metrics Unavailable</h4>
            <p className="text-xs text-slate-500 max-w-md mx-auto mt-1">
              Verify connection to the backend analytics endpoint <code>/api/v1/dashboard/stats</code>.
            </p>
          </div>
        )}
      </div>

      {stats && (canSeeLifecycle || canSeePayrollInt || canSeeAssetInt || canSeeCompliance) && (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {lifecycle && (
            <Link to="/lifecycle-control-tower" className="block group">
              <Card hoverEffect>
                <CardContent className="p-4 flex items-center justify-between">
                  <div>
                    <p className="text-[11px] font-semibold uppercase text-slate-500">Lifecycle Readiness</p>
                    <p className="text-xl font-bold text-slate-900 mt-0.5">{lifecycle.averageReadinessScore}%</p>
                    <p className="text-[11px] text-slate-500">
                      {lifecycle.blockedTasksCount} blocked • {lifecycle.overdueSlaCount} overdue
                    </p>
                  </div>
                  <Activity className="w-5 h-5 text-brand-600 group-hover:scale-110 transition-transform" />
                </CardContent>
              </Card>
            </Link>
          )}
          {payrollInt && (
            <Link to="/payroll-intelligence" className="block group">
              <Card hoverEffect>
                <CardContent className="p-4 flex items-center justify-between">
                  <div>
                    <p className="text-[11px] font-semibold uppercase text-slate-500">Payroll Variance Queue</p>
                    <p className="text-xl font-bold text-amber-700 mt-0.5">{payrollInt.unacknowledgedAlerts} Alerts</p>
                    <p className="text-[11px] text-slate-500">{payrollInt.simulationsRun} simulations logged</p>
                  </div>
                  <CreditCard className="w-5 h-5 text-amber-600 group-hover:scale-110 transition-transform" />
                </CardContent>
              </Card>
            </Link>
          )}
          {assetInt && (
            <Link to="/asset-intelligence" className="block group">
              <Card hoverEffect>
                <CardContent className="p-4 flex items-center justify-between">
                  <div>
                    <p className="text-[11px] font-semibold uppercase text-slate-500">Asset Net Book Value</p>
                    <p className="text-xl font-bold text-emerald-700 mt-0.5">
                      {formatCurrency(assetInt.totalCurrentBookValue)}
                    </p>
                    <p className="text-[11px] text-slate-500">{assetInt.warrantyExpiringOrExpiredCount} warranty alerts</p>
                  </div>
                  <TrendingDown className="w-5 h-5 text-emerald-600 group-hover:scale-110 transition-transform" />
                </CardContent>
              </Card>
            </Link>
          )}
          {compliance && (
            <Link to="/compliance" className="block group">
              <Card hoverEffect>
                <CardContent className="p-4 flex items-center justify-between">
                  <div>
                    <p className="text-[11px] font-semibold uppercase text-slate-500">SHA-256 Audit Chain</p>
                    <p className="text-xl font-bold text-slate-900 mt-0.5">
                      {compliance.integrity.valid ? 'Verified Intact' : 'Alert'}
                    </p>
                    <p className="text-[11px] text-slate-500">
                      {compliance.integrity.chainedLogs} chained • {compliance.processedOutboxEvents} events
                    </p>
                  </div>
                  <ShieldCheck className="w-5 h-5 text-emerald-600 group-hover:scale-110 transition-transform" />
                </CardContent>
              </Card>
            </Link>
          )}
        </div>
      )}

      {stats && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <Card>
            <CardHeader>
              <CardTitle>Headcount by Department</CardTitle>
            </CardHeader>
            <CardContent>
              <div className="h-72 w-full pt-4">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={stats.departmentBreakdown} margin={{ top: 10, right: 10, left: -20, bottom: 20 }}>
                    <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f1f5f9" />
                    <XAxis
                      dataKey="department"
                      tick={{ fontSize: 10, fill: '#64748b' }}
                      angle={-20}
                      textAnchor="end"
                    />
                    <YAxis tick={{ fontSize: 11, fill: '#64748b' }} />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: '#1e293b',
                        borderColor: '#334155',
                        borderRadius: '8px',
                        color: '#fff',
                        fontSize: '12px',
                      }}
                    />
                    <Bar dataKey="count" fill="#0284c7" radius={[4, 4, 0, 0]} name="Employees" />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>Monthly Payroll Spend (INR)</CardTitle>
            </CardHeader>
            <CardContent>
              <div className="h-72 w-full pt-4">
                <ResponsiveContainer width="100%" height="100%">
                  <AreaChart data={stats.monthlyPayrollTrends} margin={{ top: 10, right: 10, left: 10, bottom: 0 }}>
                    <defs>
                      <linearGradient id="payrollGradient" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="5%" stopColor="#10b981" stopOpacity={0.3} />
                        <stop offset="95%" stopColor="#10b981" stopOpacity={0} />
                      </linearGradient>
                    </defs>
                    <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f1f5f9" />
                    <XAxis dataKey="month" tick={{ fontSize: 11, fill: '#64748b' }} />
                    <YAxis
                      tick={{ fontSize: 11, fill: '#64748b' }}
                      tickFormatter={(val: number) => `₹${(val / 100000).toFixed(0)}L`}
                    />
                    <Tooltip
                      formatter={(val: number | string) => [formatCurrency(Number(val)), 'Gross Pay']}
                      contentStyle={{
                        backgroundColor: '#1e293b',
                        borderColor: '#334155',
                        borderRadius: '8px',
                        color: '#fff',
                        fontSize: '12px',
                      }}
                    />
                    <Area
                      type="monotone"
                      dataKey="grossPay"
                      stroke="#10b981"
                      strokeWidth={2}
                      fillOpacity={1}
                      fill="url(#payrollGradient)"
                      name="Gross Pay"
                    />
                  </AreaChart>
                </ResponsiveContainer>
              </div>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>Asset Allocation Status</CardTitle>
            </CardHeader>
            <CardContent>
              <div className="h-72 w-full pt-4">
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart>
                    <Pie
                      data={stats.assetDistribution || []}
                      dataKey="count"
                      nameKey="status"
                      cx="50%"
                      cy="50%"
                      innerRadius={45}
                      outerRadius={78}
                      paddingAngle={4}
                    >
                      {(stats.assetDistribution || []).map((entry, idx) => (
                        <Cell key={entry.status} fill={ASSET_CHART_COLORS[idx % ASSET_CHART_COLORS.length]} />
                      ))}
                    </Pie>
                    <Tooltip />
                  </PieChart>
                </ResponsiveContainer>
              </div>
            </CardContent>
          </Card>
        </div>
      )}

      {stats && stats.recentActivity && stats.recentActivity.length > 0 && (
        <Card>
          <CardHeader>
            <CardTitle>Recent Enterprise Activity</CardTitle>
          </CardHeader>
          <CardContent className="p-0">
            <div className="divide-y divide-slate-100">
              {stats.recentActivity.map((activity) => (
                <div key={activity.id} className="p-4 flex items-center justify-between text-xs sm:text-sm hover:bg-slate-50 transition-colors">
                  <div className="flex items-center gap-3">
                    <div className="w-8 h-8 rounded-lg bg-slate-100 text-slate-600 flex items-center justify-center shrink-0">
                      <Clock className="w-4 h-4" />
                    </div>
                    <div>
                      <p className="font-semibold text-slate-900">{activity.title}</p>
                      <p className="text-xs text-slate-500">
                        Initiated by <span className="font-medium text-slate-700">{activity.user}</span> ({activity.category})
                      </p>
                    </div>
                  </div>
                  <span className="text-xs text-slate-400 font-mono">
                    {formatDate(activity.timestamp, 'dd MMM, HH:mm')}
                  </span>
                </div>
              ))}
            </div>
          </CardContent>
        </Card>
      )}
    </div>
  );
};
