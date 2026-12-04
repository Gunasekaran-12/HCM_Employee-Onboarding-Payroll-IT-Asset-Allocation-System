import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { onboardingApi } from '@/services/api/onboarding.api';
import { CreateOnboardingInput } from '@/types/onboarding.types';
import { ApiError, PaginationParams } from '@/types/common.types';
import { toast } from 'sonner';

export const ONBOARDING_KEYS = {
  all: ['onboarding'] as const,
  lists: () => [...ONBOARDING_KEYS.all, 'list'] as const,
  list: (params?: PaginationParams & { status?: string }) => [...ONBOARDING_KEYS.lists(), params] as const,
  details: () => [...ONBOARDING_KEYS.all, 'detail'] as const,
  detail: (id: string) => [...ONBOARDING_KEYS.details(), id] as const,
};

export function useOnboardingList(params?: PaginationParams & { status?: string }, enabled = true) {
  return useQuery({
    queryKey: ONBOARDING_KEYS.list(params),
    queryFn: () => onboardingApi.getAll(params),
    enabled,
    staleTime: 60 * 1000,
  });
}

export function useOnboarding(id: string | undefined) {
  return useQuery({
    queryKey: ONBOARDING_KEYS.detail(id || ''),
    queryFn: () => onboardingApi.getById(id!),
    enabled: Boolean(id),
    staleTime: 60 * 1000,
  });
}

export function useInitiateOnboarding() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (data: CreateOnboardingInput) => onboardingApi.initiate(data),
    onSuccess: (candidate) => {
      queryClient.invalidateQueries({ queryKey: ONBOARDING_KEYS.lists() });
      toast.success(`Onboarding workflow initiated for ${candidate.candidateName}`);
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to initiate onboarding workflow');
    },
  });
}

export function useUpdateOnboardingTask(candidateId?: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ taskId, isCompleted, notes }: { taskId: string; isCompleted: boolean; notes?: string }) =>
      onboardingApi.updateTaskStatus(taskId, isCompleted, notes),
    onSuccess: () => {
      if (candidateId) {
        queryClient.invalidateQueries({ queryKey: ONBOARDING_KEYS.detail(candidateId) });
      }
      queryClient.invalidateQueries({ queryKey: ONBOARDING_KEYS.lists() });
      toast.success('Onboarding task updated');
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to update onboarding task');
    },
  });
}

export function useApproveOnboarding() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, notes }: { id: string; notes?: string }) =>
      onboardingApi.approveOnboarding(id, notes),
    onSuccess: (record) => {
      queryClient.invalidateQueries({ queryKey: ONBOARDING_KEYS.lists() });
      queryClient.invalidateQueries({ queryKey: ONBOARDING_KEYS.detail(record.id) });
      toast.success(`Onboarding approved for ${record.candidateName}. Employee profile activated.`);
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to approve onboarding');
    },
  });
}

export function useRejectOnboarding() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, notes }: { id: string; notes?: string }) =>
      onboardingApi.rejectOnboarding(id, notes),
    onSuccess: (record) => {
      queryClient.invalidateQueries({ queryKey: ONBOARDING_KEYS.lists() });
      queryClient.invalidateQueries({ queryKey: ONBOARDING_KEYS.detail(record.id) });
      toast.info(`Onboarding rejected for ${record.candidateName}.`);
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to reject onboarding');
    },
  });
}
