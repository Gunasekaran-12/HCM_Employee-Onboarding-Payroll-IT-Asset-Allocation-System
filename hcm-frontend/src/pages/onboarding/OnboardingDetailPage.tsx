import React, { useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  Laptop,
  CreditCard,
  UserCheck,
  ArrowLeft,
  Calendar,
  Mail,
} from 'lucide-react';
import {
  useOnboarding,
  useUpdateOnboardingTask,
  useApproveOnboarding,
  useRejectOnboarding,
} from '@/hooks/useOnboarding';
import { useAuth } from '@/features/auth/AuthContext';
import { HR_ROLES } from '@/constants';
import { OnboardingTask } from '@/types/onboarding.types';
import { Button } from '@/components/common/Button';
import { Badge } from '@/components/common/Badge';
import { Card, CardHeader, CardTitle, CardContent } from '@/components/common/Card';
import { Breadcrumbs } from '@/components/common/Breadcrumbs';
import { ConfirmationDialog } from '@/components/common/ConfirmationDialog';
import { ErrorBanner } from '@/components/feedback/ErrorBanner';
import { LoadingSpinner } from '@/components/feedback/LoadingSpinner';
import { formatDate, formatEnum } from '@/utils/formatters';

export const OnboardingDetailPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();

  const { hasAnyRole } = useAuth();
  const canApprove = hasAnyRole(HR_ROLES);
  const [isApproveDialogOpen, setIsApproveDialogOpen] = useState(false);
  const [isRejectDialogOpen, setIsRejectDialogOpen] = useState(false);

  const { data: record, isLoading, error, refetch } = useOnboarding(id);
  const updateTaskMutation = useUpdateOnboardingTask(id);
  const approveMutation = useApproveOnboarding();
  const rejectMutation = useRejectOnboarding();

  if (isLoading) {
    return (
      <div className="min-h-[50vh] flex items-center justify-center">
        <LoadingSpinner size="lg" message="Loading onboarding checklist..." />
      </div>
    );
  }

  if (error || !record) {
    return (
      <div className="space-y-4">
        <Breadcrumbs items={[{ label: 'Onboarding', path: '/onboarding' }, { label: 'Details' }]} />
        <ErrorBanner
          error={error || new Error('Onboarding candidate record could not be found.')}
          title="Onboarding Record Not Found"
          onRetry={() => refetch()}
        />
        <Button variant="outline" size="sm" onClick={() => navigate('/onboarding')} leftIcon={<ArrowLeft className="w-4 h-4" />}>
          Back to Pipeline
        </Button>
      </div>
    );
  }

  const handleToggleTask = (task: OnboardingTask) => {
    updateTaskMutation.mutate({
      taskId: task.id,
      isCompleted: !task.isCompleted,
    });
  };

  const handleConfirmApproval = async () => {
    await approveMutation.mutateAsync({
      id: record.id,
      notes: 'Final onboarding approval granted. Employee profile active.',
    });
    setIsApproveDialogOpen(false);
  };

  const handleConfirmReject = async () => {
    await rejectMutation.mutateAsync({
      id: record.id,
      notes: 'Onboarding rejected after review.',
    });
    setIsRejectDialogOpen(false);
  };

  // Group tasks by owner role
  const employeeTasks = record.tasks.filter((t) => t.ownerRole === 'EMPLOYEE');
  const hrTasks = record.tasks.filter((t) => t.ownerRole === 'HR');
  const itTasks = record.tasks.filter((t) => t.ownerRole === 'IT');
  const financeTasks = record.tasks.filter((t) => t.ownerRole === 'FINANCE');

  const renderTaskList = (tasks: OnboardingTask[], icon: React.ReactNode, title: string) => (
    <Card className="mb-6">
      <CardHeader>
        <div className="flex items-center gap-2">
          {icon}
          <CardTitle>{title}</CardTitle>
          <span className="text-xs text-slate-400 font-normal">
            ({tasks.filter((t) => t.isCompleted).length}/{tasks.length} completed)
          </span>
        </div>
      </CardHeader>
      <CardContent className="p-0">
        <div className="divide-y divide-slate-100">
          {tasks.map((task) => (
            <div
              key={task.id}
              className={`p-4 flex items-start gap-3.5 transition-colors ${task.isCompleted ? 'bg-slate-50/50' : 'hover:bg-slate-50/80'
                }`}
            >
              <input
                type="checkbox"
                checked={task.isCompleted}
                onChange={() => handleToggleTask(task)}
                disabled={record.status === 'COMPLETED' || updateTaskMutation.isPending}
                className="mt-1 h-4 w-4 rounded border-slate-300 text-brand-600 focus:ring-brand-500 cursor-pointer disabled:cursor-not-allowed"
              />
              <div className="flex-1">
                <div className="flex items-center justify-between">
                  <h4
                    className={`text-sm font-semibold ${task.isCompleted ? 'line-through text-slate-400' : 'text-slate-800'
                      }`}
                  >
                    {task.title}
                  </h4>
                  <span className="text-[11px] text-slate-400 font-mono">
                    Due: {formatDate(task.dueDate)}
                  </span>
                </div>
                <p className="text-xs text-slate-500 mt-0.5">{task.description}</p>
              </div>
            </div>
          ))}
        </div>
      </CardContent>
    </Card>
  );

  return (
    <div className="space-y-6">
      <Breadcrumbs
        items={[
          { label: 'Onboarding', path: '/onboarding' },
          { label: record.candidateName },
        ]}
      />

      {/* Candidate Overview Header */}
      <Card>
        <CardContent className="p-6">
          <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-6">
            <div>
              <div className="flex items-center gap-3">
                <h1 className="text-xl sm:text-2xl font-bold text-slate-900">
                  {record.candidateName}
                </h1>
                <Badge variant={record.status === 'COMPLETED' ? 'success' : 'brand'}>
                  {record.status}
                </Badge>
              </div>
              <div className="flex flex-wrap items-center gap-4 text-xs text-slate-500 mt-1 font-medium">
                <span>{record.designation}</span>
                <span>•</span>
                <span>{formatEnum(record.department)}</span>
                <span>•</span>
                <span className="flex items-center gap-1">
                  <Mail className="w-3.5 h-3.5" />
                  {record.email}
                </span>
                <span className="flex items-center gap-1">
                  <Calendar className="w-3.5 h-3.5" />
                  Expected: {formatDate(record.expectedJoiningDate)}
                </span>
              </div>
            </div>

            {canApprove && record.status !== 'COMPLETED' && record.status !== 'REJECTED' && (
              <div className="flex items-center gap-2">
                <Button
                  variant="outline"
                  onClick={() => setIsRejectDialogOpen(true)}
                >
                  Reject
                </Button>
                <Button
                  variant="primary"
                  onClick={() => setIsApproveDialogOpen(true)}
                  leftIcon={<UserCheck className="w-4 h-4" />}
                >
                  Sign Off & Approve Onboarding
                </Button>
              </div>
            )}
          </div>

          {/* Progress Bar */}
          <div className="mt-6 pt-5 border-t border-slate-100">
            <div className="flex items-center justify-between text-xs font-semibold text-slate-700 mb-1.5">
              <span>Overall Completion</span>
              <span>{record.progressPercent}%</span>
            </div>
            <div className="w-full bg-slate-100 rounded-full h-2.5 overflow-hidden">
              <div
                className="bg-brand-600 h-2.5 rounded-full transition-all duration-500"
                style={{ width: `${record.progressPercent}%` }}
              />
            </div>
          </div>
        </CardContent>
      </Card>

      {/* Checklists Grouped by Department Owner */}
      <div>
        {employeeTasks.length > 0 &&
          renderTaskList(employeeTasks, <UserCheck className="w-4 h-4 text-slate-600" />, 'Candidate Self-Service Submissions')}
        {hrTasks.length > 0 &&
          renderTaskList(hrTasks, <UserCheck className="w-4 h-4 text-blue-600" />, 'HR & Legal Verification Tasks')}
        {itTasks.length > 0 &&
          renderTaskList(itTasks, <Laptop className="w-4 h-4 text-purple-600" />, 'IT Hardware & Access Provisioning')}
        {financeTasks.length > 0 &&
          renderTaskList(financeTasks, <CreditCard className="w-4 h-4 text-emerald-600" />, 'Finance & Payroll Setup Tasks')}
      </div>

      {/* Confirmation Dialogs */}
      <ConfirmationDialog
        isOpen={isApproveDialogOpen}
        onClose={() => setIsApproveDialogOpen(false)}
        onConfirm={handleConfirmApproval}
        title="Approve Onboarding"
        message={`Are you sure you want to sign off onboarding for ${record.candidateName}? This will finalize departmental checklists and convert this candidate into an active enterprise employee.`}
        confirmText="Confirm & Approve"
        isLoading={approveMutation.isPending}
      />

      <ConfirmationDialog
        isOpen={isRejectDialogOpen}
        onClose={() => setIsRejectDialogOpen(false)}
        onConfirm={handleConfirmReject}
        title="Reject Onboarding"
        message={`Reject candidate onboarding for ${record.candidateName}?`}
        confirmText="Confirm Rejection"
        isLoading={rejectMutation.isPending}
      />
    </div>
  );
};
