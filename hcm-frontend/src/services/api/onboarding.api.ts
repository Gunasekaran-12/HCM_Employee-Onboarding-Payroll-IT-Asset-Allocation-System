import { apiClient, unwrapData, unwrapPaged } from './client';
import { OnboardingRecord, CreateOnboardingInput } from '@/types/onboarding.types';
import { ApiResponse, PaginatedResponse, PaginationParams } from '@/types/common.types';

export const onboardingApi = {
  getAll: async (params?: PaginationParams & { status?: string }): Promise<PaginatedResponse<OnboardingRecord>> => {
    const response = await apiClient.get<ApiResponse<PaginatedResponse<OnboardingRecord>> | PaginatedResponse<OnboardingRecord>>(
      '/onboarding',
      { params }
    );
    return unwrapPaged(response.data);
  },

  getById: async (id: string): Promise<OnboardingRecord> => {
    const response = await apiClient.get<ApiResponse<OnboardingRecord> | OnboardingRecord>(`/onboarding/${id}`);
    return unwrapData(response.data);
  },

  initiate: async (data: CreateOnboardingInput): Promise<OnboardingRecord> => {
    const response = await apiClient.post<ApiResponse<OnboardingRecord> | OnboardingRecord>('/onboarding', data);
    return unwrapData(response.data);
  },

  updateTaskStatus: async (taskId: string, isCompleted: boolean, notes?: string): Promise<void> => {
    await apiClient.patch(`/onboarding/tasks/${taskId}`, { isCompleted, notes });
  },

  approveOnboarding: async (id: string, notes?: string): Promise<OnboardingRecord> => {
    const response = await apiClient.post<ApiResponse<OnboardingRecord> | OnboardingRecord>(`/onboarding/${id}/approve`, {
      notes,
    });
    return unwrapData(response.data);
  },

  rejectOnboarding: async (id: string, notes?: string): Promise<OnboardingRecord> => {
    const response = await apiClient.post<ApiResponse<OnboardingRecord> | OnboardingRecord>(`/onboarding/${id}/reject`, {
      notes,
    });
    return unwrapData(response.data);
  },
};
