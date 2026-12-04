import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { payrollApi } from '@/services/api/payroll.api';
import { CreatePayrollRunInput, ConfigureSalaryInput } from '@/types/payroll.types';
import { ApiError, PaginationParams } from '@/types/common.types';
import { toast } from 'sonner';

export const PAYROLL_KEYS = {
  all: ['payroll'] as const,
  structures: () => [...PAYROLL_KEYS.all, 'structures'] as const,
  salaryHistory: (employeeId: string) => [...PAYROLL_KEYS.all, 'salary-history', employeeId] as const,
  runs: (params?: PaginationParams) => [...PAYROLL_KEYS.all, 'runs', params] as const,
  records: (params?: PaginationParams & { period?: string; employeeId?: string }) =>
    [...PAYROLL_KEYS.all, 'records', params] as const,
  payslip: (id: string) => [...PAYROLL_KEYS.all, 'payslip', id] as const,
};

export function useSalaryStructures(enabled = true) {
  return useQuery({
    queryKey: PAYROLL_KEYS.structures(),
    queryFn: () => payrollApi.getStructures(),
    enabled,
    staleTime: 60 * 1000,
  });
}

export function useEmployeeSalaryHistory(employeeId: string | undefined) {
  return useQuery({
    queryKey: PAYROLL_KEYS.salaryHistory(employeeId || ''),
    queryFn: () => payrollApi.getSalaryHistory(employeeId!),
    enabled: Boolean(employeeId),
    staleTime: 60 * 1000,
  });
}

export function useConfigureSalary() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (data: ConfigureSalaryInput) => payrollApi.configureSalary(data),
    onSuccess: (_res, vars) => {
      queryClient.invalidateQueries({ queryKey: PAYROLL_KEYS.salaryHistory(vars.employeeId) });
      toast.success('Employee salary structure saved and historical record preserved');
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to save salary structure');
    },
  });
}

export function usePayrollRuns(params?: PaginationParams, enabled = true) {
  return useQuery({
    queryKey: PAYROLL_KEYS.runs(params),
    queryFn: () => payrollApi.getRuns(params),
    enabled,
    staleTime: 60 * 1000,
  });
}

export function usePayrollRecords(params?: PaginationParams & { period?: string; employeeId?: string }, enabled = true) {
  return useQuery({
    queryKey: PAYROLL_KEYS.records(params),
    queryFn: () => payrollApi.getRecords(params),
    enabled,
    staleTime: 60 * 1000,
  });
}

export function usePayslip(id: string | undefined) {
  return useQuery({
    queryKey: PAYROLL_KEYS.payslip(id || ''),
    queryFn: () => payrollApi.getPayslip(id!),
    enabled: Boolean(id),
    staleTime: 60 * 1000,
  });
}

export function useCreatePayrollRun() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (data: CreatePayrollRunInput) => payrollApi.createRun(data),
    onSuccess: (run) => {
      queryClient.invalidateQueries({ queryKey: PAYROLL_KEYS.all });
      toast.success(`Payroll period ${run.period} initialized in Draft state`);
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to initialize payroll run');
    },
  });
}

export function useProcessPayrollRun() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (runId: string) => payrollApi.processRun(runId),
    onSuccess: (run) => {
      queryClient.invalidateQueries({ queryKey: PAYROLL_KEYS.all });
      toast.success(`Payroll period ${run.period} processed successfully!`);
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to process payroll run');
    },
  });
}

export function useApprovePayrollRun() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ runId, comments }: { runId: string; comments?: string }) =>
      payrollApi.approveRun(runId, comments),
    onSuccess: (run) => {
      queryClient.invalidateQueries({ queryKey: PAYROLL_KEYS.all });
      toast.success(`Payroll run ${run.period} approved! Payslips released.`);
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to approve payroll run');
    },
  });
}

export function useRejectPayrollRun() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ runId, comments }: { runId: string; comments?: string }) =>
      payrollApi.rejectRun(runId, comments),
    onSuccess: (run) => {
      queryClient.invalidateQueries({ queryKey: PAYROLL_KEYS.all });
      toast.info(`Payroll run ${run.period} rejected.`);
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to reject payroll run');
    },
  });
}
