import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { approvalApi } from '@/services/api/approval.api';
import { ApprovalActionInput } from '@/types/approval.types';
import { ApiError, PaginationParams } from '@/types/common.types';
import { toast } from 'sonner';

export const APPROVAL_KEYS = {
  all: ['approvals'] as const,
  pending: (params?: PaginationParams & { category?: string }) => [...APPROVAL_KEYS.all, 'pending', params] as const,
  auditTrail: (params?: PaginationParams & { entityType?: string; entityId?: string }) =>
    [...APPROVAL_KEYS.all, 'audit-trail', params] as const,
};

export function usePendingApprovals(params?: PaginationParams & { category?: string }) {
  return useQuery({
    queryKey: APPROVAL_KEYS.pending(params),
    queryFn: () => approvalApi.getPending(params),
    staleTime: 30 * 1000,
  });
}

export function useAuditTrail(params?: PaginationParams & { entityType?: string; entityId?: string }) {
  return useQuery({
    queryKey: APPROVAL_KEYS.auditTrail(params),
    queryFn: () => approvalApi.getAuditTrail(params),
    staleTime: 60 * 1000,
  });
}

export function useActOnApproval() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (data: ApprovalActionInput) => approvalApi.actOnApproval(data),
    onSuccess: (_, variables) => {
      queryClient.invalidateQueries({ queryKey: APPROVAL_KEYS.all });
      toast.success(`Action '${variables.action}' recorded successfully.`);
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to submit approval action');
    },
  });
}
