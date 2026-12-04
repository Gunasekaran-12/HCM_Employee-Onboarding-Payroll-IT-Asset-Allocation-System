import { apiClient, unwrapData, unwrapPaged } from './client';
import { AuthResponse, CreateUserInput, LoginCredentials, LoginHistoryEntry, Role, User } from '@/types/auth.types';
import { ApiResponse, PaginatedResponse, PaginationParams } from '@/types/common.types';

export const authApi = {
  login: async (credentials: LoginCredentials): Promise<AuthResponse> => {
    const response = await apiClient.post<ApiResponse<AuthResponse> | AuthResponse>('/auth/login', credentials);
    return unwrapData(response.data);
  },

  refresh: async (): Promise<AuthResponse> => {
    const response = await apiClient.post<ApiResponse<AuthResponse> | AuthResponse>('/auth/refresh', {});
    return unwrapData(response.data);
  },

  getCurrentUser: async (): Promise<User> => {
    const response = await apiClient.get<ApiResponse<User> | User>('/auth/me');
    return unwrapData(response.data);
  },

  logout: async (): Promise<void> => {
    try {
      await apiClient.post('/auth/logout');
    } catch {
      // Clear local session regardless of backend error
    }
  },

  logoutAll: async (): Promise<void> => {
    await apiClient.post('/auth/logout-all');
  },

  changePassword: async (currentPassword: string, newPassword: string): Promise<void> => {
    await apiClient.post('/auth/change-password', { currentPassword, newPassword });
  },

  forgotPassword: async (email: string): Promise<void> => {
    await apiClient.post('/auth/forgot-password', { email });
  },

  resetPassword: async (token: string, newPassword: string): Promise<void> => {
    await apiClient.post('/auth/reset-password', { token, newPassword });
  },
};

export const adminUsersApi = {
  listUsers: async (params?: PaginationParams & { search?: string }): Promise<PaginatedResponse<User>> => {
    const response = await apiClient.get<ApiResponse<PaginatedResponse<User>> | PaginatedResponse<User>>('/admin/users', { params });
    return unwrapPaged(response.data);
  },

  createUser: async (data: CreateUserInput): Promise<User> => {
    const response = await apiClient.post<ApiResponse<User> | User>('/admin/users', data);
    return unwrapData(response.data);
  },

  updateRoles: async (userId: string, roles: Role[]): Promise<User> => {
    const response = await apiClient.put<ApiResponse<User> | User>(`/admin/users/${userId}/roles`, { roles });
    return unwrapData(response.data);
  },

  updateStatus: async (userId: string, payload: { active?: boolean; unlock?: boolean }): Promise<User> => {
    const response = await apiClient.patch<ApiResponse<User> | User>(`/admin/users/${userId}/status`, payload);
    return unwrapData(response.data);
  },

  getLoginHistory: async (params?: PaginationParams & { email?: string }): Promise<PaginatedResponse<LoginHistoryEntry>> => {
    const response = await apiClient.get<ApiResponse<PaginatedResponse<LoginHistoryEntry>> | PaginatedResponse<LoginHistoryEntry>>(
      '/admin/users/login-history',
      { params }
    );
    return unwrapPaged(response.data);
  },
};
