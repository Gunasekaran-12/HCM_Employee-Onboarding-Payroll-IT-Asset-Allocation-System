import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { complianceApi, employeeApi, intelligenceApi, lifecycleApi } from '@/services/api';
import { toast } from 'sonner';

export const useLifecycleOverview = (enabled = true) =>
  useQuery({
    queryKey: ['lifecycle', 'overview'],
    queryFn: () => lifecycleApi.getOverview(),
    enabled,
  });

export const useRecalculateLifecycle = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: () => lifecycleApi.recalculate(),
    onSuccess: (res) => {
      qc.invalidateQueries({ queryKey: ['lifecycle'] });
      toast.success(`Synchronized ${res.syncedPipelines} onboarding pipeline(s).`);
    },
    onError: (err: Error) => toast.error(err.message),
  });
};

export const useUpdateTaskBlocker = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ taskId, blocked, blockingReason }: { taskId: string; blocked: boolean; blockingReason?: string }) =>
      lifecycleApi.updateTaskBlock(taskId, blocked, blockingReason),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['lifecycle'] });
      qc.invalidateQueries({ queryKey: ['onboarding'] });
      toast.success('Task blocker updated.');
    },
    onError: (err: Error) => toast.error(err.message),
  });
};

export const usePayrollIntelligenceOverview = (enabled = true) =>
  useQuery({
    queryKey: ['intelligence', 'payroll'],
    queryFn: () => intelligenceApi.getPayrollOverview(),
    enabled,
  });

export const useSimulatePayroll = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: intelligenceApi.simulatePayroll,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['intelligence', 'payroll'] });
      toast.success('Payroll simulation generated for Finance comparison.');
    },
    onError: (err: Error) => toast.error(err.message),
  });
};

export const useAcknowledgeVarianceAlert = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (alertId: string) => intelligenceApi.acknowledgeAlert(alertId),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['intelligence', 'payroll'] });
      toast.success('Payroll variance alert reviewed and acknowledged.');
    },
    onError: (err: Error) => toast.error(err.message),
  });
};

export const useAssetIntelligenceOverview = (enabled = true) =>
  useQuery({
    queryKey: ['intelligence', 'assets'],
    queryFn: () => intelligenceApi.getAssetOverview(),
    enabled,
  });

export const useRecalculateAssetDepreciation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ assetId, usefulLifeMonths, salvageValue }: { assetId: string; usefulLifeMonths: number; salvageValue: number }) =>
      intelligenceApi.recalculateAssetDepreciation(assetId, usefulLifeMonths, salvageValue),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['intelligence', 'assets'] });
      toast.success('Depreciation schedule recalculated.');
    },
    onError: (err: Error) => toast.error(err.message),
  });
};

export const useSkillsCatalog = (enabled = true) =>
  useQuery({
    queryKey: ['intelligence', 'skills-catalog'],
    queryFn: () => intelligenceApi.getSkillsCatalog(),
    enabled,
  });

export const useWorkforceSkillsOverview = (enabled = true) =>
  useQuery({
    queryKey: ['intelligence', 'skills-overview'],
    queryFn: () => intelligenceApi.getSkillsOverview(),
    enabled,
  });

export const useEmployeeSkills = (employeeId?: string) =>
  useQuery({
    queryKey: ['intelligence', 'employee-skills', employeeId],
    queryFn: () => intelligenceApi.getEmployeeSkills(employeeId!),
    enabled: !!employeeId,
  });

export const useEmployeeRecommendations = (employeeId?: string) =>
  useQuery({
    queryKey: ['intelligence', 'employee-recs', employeeId],
    queryFn: () => intelligenceApi.getRecommendations(employeeId!),
    enabled: !!employeeId,
  });

export const useUpsertEmployeeSkill = (employeeId?: string) => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: intelligenceApi.upsertEmployeeSkill,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['intelligence', 'skills-overview'] });
      if (employeeId) {
        qc.invalidateQueries({ queryKey: ['intelligence', 'employee-skills', employeeId] });
        qc.invalidateQueries({ queryKey: ['intelligence', 'employee-recs', employeeId] });
      }
      toast.success('Employee skill profile updated.');
    },
    onError: (err: Error) => toast.error(err.message),
  });
};

export const useAddCertification = (employeeId?: string) => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: intelligenceApi.addCertification,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['intelligence', 'skills-overview'] });
      if (employeeId) {
        qc.invalidateQueries({ queryKey: ['intelligence', 'employee-certs', employeeId] });
      }
      toast.success('Certification saved.');
    },
    onError: (err: Error) => toast.error(err.message),
  });
};

export const useEmployeeTransfers = (employeeId?: string) =>
  useQuery({
    queryKey: ['employees', employeeId, 'transfers'],
    queryFn: () => employeeApi.getTransfers(employeeId!),
    enabled: !!employeeId,
  });

export const useCreateTransfer = (employeeId?: string) => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: {
      changeType: string;
      targetDepartment: string;
      targetDesignation: string;
      effectiveDate?: string;
      reason: string;
      approveImmediately?: boolean;
    }) => employeeApi.createTransfer(employeeId!, payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['employees'] });
      qc.invalidateQueries({ queryKey: ['lifecycle'] });
      toast.success('Transfer / promotion recorded.');
    },
    onError: (err: Error) => toast.error(err.message),
  });
};

export const useApproveTransfer = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (transferId: string) => employeeApi.approveTransfer(transferId),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['employees'] });
      qc.invalidateQueries({ queryKey: ['lifecycle'] });
      toast.success('Transfer / promotion executed.');
    },
    onError: (err: Error) => toast.error(err.message),
  });
};

export const useAllExits = (enabled = true) =>
  useQuery({
    queryKey: ['employees', 'exits'],
    queryFn: () => employeeApi.getAllExits(),
    enabled,
  });

export const useEmployeeExits = (employeeId?: string) =>
  useQuery({
    queryKey: ['employees', employeeId, 'exits'],
    queryFn: () => employeeApi.getEmployeeExits(employeeId!),
    enabled: !!employeeId,
  });

export const useInitiateExit = (employeeId?: string) => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: { exitType: string; resignationDate?: string; lastWorkingDay: string; reason: string }) =>
      employeeApi.initiateExit(employeeId!, payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['employees'] });
      qc.invalidateQueries({ queryKey: ['intelligence', 'assets'] });
      qc.invalidateQueries({ queryKey: ['lifecycle'] });
      toast.success('Employee exit initiated with IT asset recovery tracking.');
    },
    onError: (err: Error) => toast.error(err.message),
  });
};

export const useResolveExitRecovery = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      exitId,
      assetId,
      recoveryStatus,
      returnCondition,
      conditionNotes,
    }: {
      exitId: string;
      assetId: string;
      recoveryStatus: string;
      returnCondition?: string;
      conditionNotes?: string;
    }) => employeeApi.resolveExitAssetRecovery(exitId, assetId, { recoveryStatus, returnCondition, conditionNotes }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['employees'] });
      qc.invalidateQueries({ queryKey: ['assets'] });
      qc.invalidateQueries({ queryKey: ['intelligence', 'assets'] });
      toast.success('Asset recovery status recorded.');
    },
    onError: (err: Error) => toast.error(err.message),
  });
};

export const useCompleteExit = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ exitId, clearanceExceptionReason }: { exitId: string; clearanceExceptionReason?: string }) =>
      employeeApi.completeExit(exitId, { clearanceExceptionReason }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['employees'] });
      qc.invalidateQueries({ queryKey: ['lifecycle'] });
      toast.success('Employee separation finalized.');
    },
    onError: (err: Error) => toast.error(err.message),
  });
};

export const useComplianceSummary = (enabled = true) =>
  useQuery({
    queryKey: ['compliance', 'summary'],
    queryFn: () => complianceApi.getSummary(),
    enabled,
  });

export const useComplianceLogs = (
  params: { entityType?: string; action?: string; actor?: string; correlationId?: string; page?: number; size?: number },
  enabled = true
) =>
  useQuery({
    queryKey: ['compliance', 'logs', params],
    queryFn: () => complianceApi.getLogs(params),
    enabled,
  });

export const useOutboxEvents = (params: { status?: string; page?: number; size?: number }, enabled = true) =>
  useQuery({
    queryKey: ['compliance', 'outbox', params],
    queryFn: () => complianceApi.getOutboxEvents(params),
    enabled,
  });

export const useProcessOutbox = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: () => complianceApi.processOutbox(),
    onSuccess: (res) => {
      qc.invalidateQueries({ queryKey: ['compliance'] });
      qc.invalidateQueries({ queryKey: ['notifications'] });
      toast.success(`Processed ${res.processedCount} outbox event(s).`);
    },
    onError: (err: Error) => toast.error(err.message),
  });
};

export const useRetryOutboxEvent = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => complianceApi.retryOutboxEvent(id),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['compliance'] });
      toast.success('Outbox event retried.');
    },
    onError: (err: Error) => toast.error(err.message),
  });
};
