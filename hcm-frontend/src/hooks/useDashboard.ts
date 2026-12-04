import { useQuery } from '@tanstack/react-query';
import { dashboardApi } from '@/services/api/dashboard.api';

export function useDashboardStats() {
  return useQuery({
    queryKey: ['dashboard', 'stats'],
    queryFn: () => dashboardApi.getStats(),
    staleTime: 60 * 1000,
    retry: 1,
  });
}

