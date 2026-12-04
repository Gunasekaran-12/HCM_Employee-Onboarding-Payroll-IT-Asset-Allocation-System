import { apiClient, unwrapData, unwrapPaged } from './client';
import { Asset, CreateAssetInput, AllocateAssetInput, ReturnAssetInput, AssetMaintenance } from '@/types/asset.types';
import { ApiResponse, PaginatedResponse, PaginationParams } from '@/types/common.types';

export const assetApi = {
  getAll: async (params?: PaginationParams & { type?: string; status?: string; search?: string }): Promise<PaginatedResponse<Asset>> => {
    const response = await apiClient.get<ApiResponse<PaginatedResponse<Asset>> | PaginatedResponse<Asset>>(
      '/assets',
      { params }
    );
    return unwrapPaged(response.data);
  },

  getById: async (id: string): Promise<Asset> => {
    const response = await apiClient.get<ApiResponse<Asset> | Asset>(`/assets/${id}`);
    return unwrapData(response.data);
  },

  create: async (data: CreateAssetInput): Promise<Asset> => {
    const response = await apiClient.post<ApiResponse<Asset> | Asset>('/assets', data);
    return unwrapData(response.data);
  },

  allocate: async (data: AllocateAssetInput): Promise<Asset> => {
    const response = await apiClient.post<ApiResponse<Asset> | Asset>(`/assets/${data.assetId}/allocate`, {
      employeeId: data.employeeId,
      notes: data.notes,
      expectedReturnDate: data.expectedReturnDate,
    });
    return unwrapData(response.data);
  },

  returnAsset: async (data: ReturnAssetInput): Promise<Asset> => {
    const response = await apiClient.post<ApiResponse<Asset> | Asset>(`/assets/${data.assetId}/return`, {
      condition: data.condition,
      notes: data.notes,
      sendToMaintenance: data.sendToMaintenance,
    });
    return unwrapData(response.data);
  },

  getMaintenanceHistory: async (assetId: string): Promise<AssetMaintenance[]> => {
    const response = await apiClient.get<ApiResponse<AssetMaintenance[]> | AssetMaintenance[]>(`/assets/${assetId}/maintenance`);
    return unwrapData(response.data);
  },

  recordMaintenance: async (
    assetId: string,
    payload: { issueDescription: string; vendorName?: string; maintenanceCost?: number; notes?: string }
  ): Promise<AssetMaintenance> => {
    const response = await apiClient.post<ApiResponse<AssetMaintenance> | AssetMaintenance>(
      `/assets/${assetId}/maintenance`,
      payload
    );
    return unwrapData(response.data);
  },

  completeMaintenance: async (
    maintenanceId: string,
    payload: { resolvedCondition?: string; maintenanceCost?: number; notes?: string }
  ): Promise<AssetMaintenance> => {
    const response = await apiClient.patch<ApiResponse<AssetMaintenance> | AssetMaintenance>(
      `/assets/maintenance/${maintenanceId}/complete`,
      payload
    );
    return unwrapData(response.data);
  },
};
