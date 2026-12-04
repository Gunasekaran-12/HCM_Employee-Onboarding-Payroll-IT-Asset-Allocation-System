import { apiClient, unwrapData } from './client';
import { User } from '@/types/auth.types';
import { Asset } from '@/types/asset.types';
import { ApiResponse } from '@/types/common.types';

export interface ProfileDetails extends User {
  employeeId?: string;
  employeeCode?: string;
  phone?: string;
  joiningDate?: string;
  employmentType?: string;
  status?: string;
  reportingManagerName?: string;
  allocatedAssets?: Asset[];
}

export const profileApi = {
  getProfile: async (): Promise<ProfileDetails> => {
    const response = await apiClient.get<ApiResponse<ProfileDetails> | ProfileDetails>('/profile');
    return unwrapData(response.data);
  },

  updateProfile: async (data: Partial<ProfileDetails>): Promise<ProfileDetails> => {
    const response = await apiClient.put<ApiResponse<ProfileDetails> | ProfileDetails>('/profile', data);
    return unwrapData(response.data);
  },
};
