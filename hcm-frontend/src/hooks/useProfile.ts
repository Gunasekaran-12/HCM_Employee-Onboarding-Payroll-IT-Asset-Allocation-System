import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { profileApi, ProfileDetails } from '@/services/api/profile.api';
import { ApiError } from '@/types/common.types';
import { toast } from 'sonner';

export function useProfile() {
  return useQuery({
    queryKey: ['profile'],
    queryFn: () => profileApi.getProfile(),
    staleTime: 60 * 1000,
  });
}

export function useUpdateProfile() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (data: Partial<ProfileDetails>) => profileApi.updateProfile(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['profile'] });
      toast.success('Profile details updated successfully');
    },
    onError: (err: unknown) => {
      const apiErr = err as Partial<ApiError>;
      toast.error(apiErr.message || 'Failed to update profile');
    },
  });
}

