import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { assetApi } from '@/services/api/asset.api';
import { CreateAssetInput, AllocateAssetInput, ReturnAssetInput } from '@/types/asset.types';
import { ApiError, PaginationParams } from '@/types/common.types';
import { toast } from 'sonner';

export const ASSET_KEYS = {
  all: ['assets'] as const,
  lists: () => [...ASSET_KEYS.all, 'list'] as const,
  list: (params?: PaginationParams & { type?: string; status?: string; search?: string }) =>
    [...ASSET_KEYS.lists(), params] as const,
  detail: (id: string) => [...ASSET_KEYS.all, 'detail', id] as const,
  maintenance: (id: string) => [...ASSET_KEYS.all, 'maintenance', id] as const,
};

export function useAssets(params?: PaginationParams & { type?: string; status?: string; search?: string }, enabled = true) {
  return useQuery({
    queryKey: ASSET_KEYS.list(params),
    queryFn: () => assetApi.getAll(params),
    enabled,
    staleTime: 60 * 1000,
  });
}

export function useAsset(id: string | undefined) {
  return useQuery({
    queryKey: ASSET_KEYS.detail(id || ''),
    queryFn: () => assetApi.getById(id!),
    enabled: Boolean(id),
    staleTime: 60 * 1000,
  });
}

export function useAssetMaintenance(assetId: string | undefined) {
  return useQuery({
    queryKey: ASSET_KEYS.maintenance(assetId || ''),
    queryFn: () => assetApi.getMaintenanceHistory(assetId!),
    enabled: Boolean(assetId),
    staleTime: 60 * 1000,
  });
}

export function useCreateAsset() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (data: CreateAssetInput) => assetApi.create(data),
    onSuccess: (asset) => {
      queryClient.invalidateQueries({ queryKey: ASSET_KEYS.lists() });
      toast.success(`Asset ${asset.assetTag} (${asset.name}) registered in inventory`);
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to create asset');
    },
  });
}

export function useAllocateAsset() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (data: AllocateAssetInput) => assetApi.allocate(data),
    onSuccess: (asset) => {
      queryClient.invalidateQueries({ queryKey: ASSET_KEYS.all });
      toast.success(`Asset ${asset.assetTag} allocated to ${asset.allocatedEmployeeName || 'employee'}`);
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Asset allocation failed');
    },
  });
}

export function useReturnAsset() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (data: ReturnAssetInput) => assetApi.returnAsset(data),
    onSuccess: (asset) => {
      queryClient.invalidateQueries({ queryKey: ASSET_KEYS.all });
      toast.success(`Asset ${asset.assetTag} returned (${asset.status})`);
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to return asset');
    },
  });
}

export function useRecordAssetMaintenance(assetId: string | undefined) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: { issueDescription: string; vendorName?: string; maintenanceCost?: number; notes?: string }) =>
      assetApi.recordMaintenance(assetId!, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ASSET_KEYS.all });
      toast.success('Maintenance ticket opened');
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to log maintenance');
    },
  });
}

export function useCompleteAssetMaintenance() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      maintenanceId,
      resolvedCondition,
      maintenanceCost,
      notes,
    }: {
      maintenanceId: string;
      resolvedCondition?: string;
      maintenanceCost?: number;
      notes?: string;
    }) => assetApi.completeMaintenance(maintenanceId, { resolvedCondition, maintenanceCost, notes }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ASSET_KEYS.all });
      toast.success('Maintenance ticket closed');
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to complete maintenance');
    },
  });
}
