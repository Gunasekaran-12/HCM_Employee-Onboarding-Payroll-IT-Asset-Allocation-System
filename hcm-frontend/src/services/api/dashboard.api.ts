import { apiClient, unwrapData } from './client';
import { DashboardStats } from '@/types/dashboard.types';
import { ApiResponse } from '@/types/common.types';

export const dashboardApi = {
  getStats: async (): Promise<DashboardStats> => {
    const response = await apiClient.get<ApiResponse<DashboardStats> | DashboardStats>('/dashboard/stats');
    return unwrapData(response.data);
  },
};
