import { apiClient, unwrapData } from './client';
import { Notification } from '@/types/notification.types';
import { ApiResponse } from '@/types/common.types';

export const notificationApi = {
  getAll: async (): Promise<Notification[]> => {
    const response = await apiClient.get<ApiResponse<Notification[]> | Notification[]>('/notifications');
    const data = unwrapData(response.data);
    return Array.isArray(data) ? data : [];
  },

  markAsRead: async (id: string): Promise<void> => {
    await apiClient.patch(`/notifications/${id}/read`);
  },

  markAllAsRead: async (): Promise<void> => {
    await apiClient.patch('/notifications/read-all');
  },
};
