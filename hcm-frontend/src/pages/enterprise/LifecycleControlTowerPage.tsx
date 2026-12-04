import React, { useState } from 'react';
import {
  Activity,
  AlertTriangle,
  CheckCircle2,
  Clock,
  Lock,
  RefreshCw,
  ShieldAlert,
  Unlock,
} from 'lucide-react';
import {
  useLifecycleOverview,
  useRecalculateLifecycle,
  useUpdateTaskBlocker,
} from '@/hooks/useEnterprise';
import { useAuth } from '@/features/auth/AuthContext';
import { HR_ROLES } from '@/constants';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/common/Card';
import { Badge } from '@/components/common/Badge';
import { Button } from '@/components/common/Button';
import { ErrorBanner } from '@/components/feedback/ErrorBanner';
import { LoadingSpinner } from '@/components/feedback/LoadingSpinner';
import { formatDate } from '@/utils/formatters';

export const LifecycleControlTowerPage: React.FC = () => {
  const { hasAnyRole } = useAuth();
  const canManage = hasAnyRole(HR_ROLES);
  const { data, isLoading, error, refetch } = useLifecycleOverview();
  const recalculateMutation = useRecalculateLifecycle();
  const blockerMutation = useUpdateTaskBlocker();
  const [selectedPipelineId, setSelectedPipelineId] = useState<string | null>(null);

  if (isLoading) {
    return (
      <div className="min-h-[50vh] flex items-center justify-center">
        <LoadingSpinner size="lg" message="Loading Employee Lifecycle Control Tower..." />
      </div>
    );
  }

  const activeCard =
    data?.pipelines.find((p) => p.onboardingId === selectedPipelineId) || data?.pipelines[0] || null;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 pb-2 border-b border-slate-200">
        <div>
          <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
            Employee Lifecycle Control Tower
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Real-time readiness scoring, task dependency blocking, SLA breach detection, and cross-department bottlenecks.
          </p>
        </div>
        {canManage && (
          <Button
            variant="outline"
            size="sm"
            isLoading={recalculateMutation.isPending}
            onClick={() => recalculateMutation.mutate()}
            leftIcon={<RefreshCw className="w-4 h-4" />}
          >
            Recalculate Pipelines
          </Button>
        )}
      </div>

      {error && <ErrorBanner error={error} title="Failed to load Lifecycle Control Tower" onRetry={() => refetch()} />}

      {data && (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-6 gap-4">
            <Card>
              <CardContent className="p-4">
                <p className="text-[11px] font-semibold uppercase text-slate-500">Avg Readiness</p>
                <div className="flex items-center justify-between mt-1">
                  <span className="text-2xl font-bold text-slate-900">{data.averageReadinessScore}%</span>
                  <Activity className="w-5 h-5 text-brand-600" />
                </div>
              </CardContent>
            </Card>
            <Card>
              <CardContent className="p-4">
                <p className="text-[11px] font-semibold uppercase text-slate-500">Active Pipelines</p>
                <div className="flex items-center justify-between mt-1">
                  <span className="text-2xl font-bold text-slate-900">{data.activePipelines}</span>
                  <CheckCircle2 className="w-5 h-5 text-emerald-600" />
                </div>
              </CardContent>
            </Card>
            <Card>
              <CardContent className="p-4">
                <p className="text-[11px] font-semibold uppercase text-slate-500">Overdue SLA</p>
                <div className="flex items-center justify-between mt-1">
                  <span className="text-2xl font-bold text-amber-700">{data.overdueSlaCount}</span>
                  <Clock className="w-5 h-5 text-amber-600" />
                </div>
              </CardContent>
            </Card>
            <Card>
              <CardContent className="p-4">
                <p className="text-[11px] font-semibold uppercase text-slate-500">Blocked Tasks</p>
                <div className="flex items-center justify-between mt-1">
                  <span className="text-2xl font-bold text-rose-700">{data.blockedTasksCount}</span>
                  <Lock className="w-5 h-5 text-rose-600" />
                </div>
              </CardContent>
            </Card>
            <Card>
              <CardContent className="p-4">
                <p className="text-[11px] font-semibold uppercase text-slate-500">Pending Transfers</p>
                <div className="flex items-center justify-between mt-1">
                  <span className="text-2xl font-bold text-slate-900">{data.pendingTransfersCount}</span>
                  <Badge variant="brand">Mobility</Badge>
                </div>
              </CardContent>
            </Card>
            <Card>
              <CardContent className="p-4">
                <p className="text-[11px] font-semibold uppercase text-slate-500">Blocked Exits</p>
                <div className="flex items-center justify-between mt-1">
                  <span className="text-2xl font-bold text-rose-700">{data.blockedExitsCount}</span>
                  <ShieldAlert className="w-5 h-5 text-rose-600" />
                </div>
              </CardContent>
            </Card>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
            <Card>
              <CardHeader>
                <div>
                  <CardTitle>Blocking Departments</CardTitle>
                  <CardDescription>Open, blocked, and overdue SLA workload by unit</CardDescription>
                </div>
              </CardHeader>
              <CardContent className="p-4">
                {data.blockingDepartments.length === 0 ? (
                  <p className="text-xs text-slate-500 py-4 text-center">No active task bottlenecks detected.</p>
                ) : (
                  <div className="space-y-3">
                    {data.blockingDepartments.map((dept) => (
                      <div key={dept.department} className="p-3 rounded-lg border border-slate-200 bg-slate-50/70">
                        <div className="flex items-center justify-between">
                          <span className="text-sm font-semibold text-slate-900">{dept.department}</span>
                          <Badge variant={dept.blockedTasks > 0 ? 'danger' : dept.overdueTasks > 0 ? 'warning' : 'slate'}>
                            {dept.pendingTasks} Pending
                          </Badge>
                        </div>
                        <div className="flex gap-4 mt-2 text-xs text-slate-600">
                          <span>Blocked: <strong className="text-rose-700">{dept.blockedTasks}</strong></span>
                          <span>Overdue SLA: <strong className="text-amber-700">{dept.overdueTasks}</strong></span>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </CardContent>
            </Card>

            <Card className="lg:col-span-2">
              <CardHeader>
                <div>
                  <CardTitle>Onboarding Readiness Pipelines</CardTitle>
                  <CardDescription>Click a candidate pipeline to inspect task dependencies and SLA checkpoints</CardDescription>
                </div>
              </CardHeader>
              <CardContent className="p-4">
                <div className="space-y-3">
                  {data.pipelines.map((pipe) => {
                    const selected = activeCard?.onboardingId === pipe.onboardingId;
                    return (
                      <button
                        key={pipe.onboardingId}
                        type="button"
                        onClick={() => setSelectedPipelineId(pipe.onboardingId)}
                        className={`w-full text-left p-4 rounded-xl border transition-all ${
                          selected ? 'border-brand-500 bg-brand-50/30 shadow-xs' : 'border-slate-200 hover:border-slate-300 bg-white'
                        }`}
                      >
                        <div className="flex flex-wrap items-center justify-between gap-2">
                          <div>
                            <h4 className="text-sm font-semibold text-slate-900">{pipe.candidateName}</h4>
                            <p className="text-xs text-slate-500">
                              {pipe.department} • {pipe.designation}
                              {pipe.expectedJoiningDate ? ` • Joining ${formatDate(pipe.expectedJoiningDate)}` : ''}
                            </p>
                          </div>
                          <div className="flex items-center gap-2">
                            <Badge variant={pipe.readinessScore >= 80 ? 'success' : pipe.readinessScore >= 50 ? 'warning' : 'danger'}>
                              Readiness {pipe.readinessScore}/100
                            </Badge>
                            <Badge variant="slate">{pipe.status}</Badge>
                          </div>
                        </div>
                        <div className="mt-3 w-full bg-slate-100 rounded-full h-2 overflow-hidden">
                          <div
                            className="bg-navy-800 h-2 rounded-full transition-all"
                            style={{ width: `${pipe.progressPercent}%` }}
                          />
                        </div>
                        <div className="flex flex-wrap items-center justify-between gap-2 mt-2 text-xs text-slate-500">
                          <span>{pipe.completedTasks}/{pipe.totalTasks} tasks complete ({pipe.progressPercent}%)</span>
                          {pipe.blockingSummary && (
                            <span className="text-rose-700 font-medium flex items-center gap-1">
                              <AlertTriangle className="w-3.5 h-3.5" />
                              {pipe.blockingSummary}
                            </span>
                          )}
                        </div>
                      </button>
                    );
                  })}
                </div>
              </CardContent>
            </Card>
          </div>

          {activeCard && (
            <Card>
              <CardHeader>
                <div>
                  <CardTitle>Pipeline Tasks & Dependency Enforcement — {activeCard.candidateName}</CardTitle>
                  <CardDescription>
                    Prerequisite tasks automatically lock downstream checkpoints until completed.
                  </CardDescription>
                </div>
              </CardHeader>
              <CardContent className="p-0 overflow-x-auto">
                <table className="w-full text-left border-collapse text-xs sm:text-sm">
                  <thead className="bg-slate-50 border-b border-slate-200 text-slate-500 uppercase text-[11px]">
                    <tr>
                      <th className="py-3 px-4">Task</th>
                      <th className="py-3 px-4">Department</th>
                      <th className="py-3 px-4">SLA Due</th>
                      <th className="py-3 px-4">State</th>
                      <th className="py-3 px-4">Blocker / Dependency Detail</th>
                      <th className="py-3 px-4 text-right">Action</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {activeCard.tasks.map((task) => (
                      <tr key={task.taskId} className="hover:bg-slate-50/70">
                        <td className="py-3 px-4 font-medium text-slate-900">
                          {task.title}
                          {task.dependsOnTaskIds.length > 0 && (
                            <span className="ml-2 text-[11px] text-brand-700 font-normal">
                              ({task.dependsOnTaskIds.length} prerequisite)
                            </span>
                          )}
                        </td>
                        <td className="py-3 px-4 text-slate-600">{task.assignedDepartment} ({task.ownerRole})</td>
                        <td className="py-3 px-4 font-mono text-xs text-slate-600">
                          {task.dueDate ? formatDate(task.dueDate) : '—'}
                          {task.overdueSla && (
                            <Badge variant="warning" size="sm" className="ml-2">OVERDUE</Badge>
                          )}
                        </td>
                        <td className="py-3 px-4">
                          {task.completed ? (
                            <Badge variant="success">COMPLETED</Badge>
                          ) : task.blocked ? (
                            <Badge variant="danger">BLOCKED</Badge>
                          ) : (
                            <Badge variant="slate">{task.status}</Badge>
                          )}
                        </td>
                        <td className="py-3 px-4 text-xs text-slate-600">{task.blockingReason || '—'}</td>
                        <td className="py-3 px-4 text-right">
                          {!task.completed && (
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={blockerMutation.isPending}
                              onClick={() =>
                                blockerMutation.mutate({
                                  taskId: task.taskId,
                                  blocked: !task.blocked,
                                  blockingReason: !task.blocked ? 'Manual departmental hold queued' : undefined,
                                })
                              }
                              leftIcon={task.blocked ? <Unlock className="w-3.5 h-3.5" /> : <Lock className="w-3.5 h-3.5" />}
                            >
                              {task.blocked ? 'Unblock' : 'Flag Blocker'}
                            </Button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </CardContent>
            </Card>
          )}
        </>
      )}
    </div>
  );
};
