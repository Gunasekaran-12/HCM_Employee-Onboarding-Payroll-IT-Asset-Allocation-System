import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { employeeApi } from '@/services/api/employee.api';
import {
  CreateEmployeeInput,
  UpdateEmployeeInput,
  EmployeeFilterParams,
  EmploymentStatus,
} from '@/types/employee.types';
import { ApiError } from '@/types/common.types';
import { toast } from 'sonner';

export const EMPLOYEE_KEYS = {
  all: ['employees'] as const,
  lists: () => [...EMPLOYEE_KEYS.all, 'list'] as const,
  list: (filters: EmployeeFilterParams) => [...EMPLOYEE_KEYS.lists(), filters] as const,
  details: () => [...EMPLOYEE_KEYS.all, 'detail'] as const,
  detail: (id: string) => [...EMPLOYEE_KEYS.details(), id] as const,
  documents: (id: string) => [...EMPLOYEE_KEYS.all, 'documents', id] as const,
  history: (id: string) => [...EMPLOYEE_KEYS.all, 'history', id] as const,
};

export function useEmployees(filters: EmployeeFilterParams = {}, enabled = true) {
  return useQuery({
    queryKey: EMPLOYEE_KEYS.list(filters),
    queryFn: () => employeeApi.getAll(filters),
    enabled,
    staleTime: 60 * 1000,
  });
}

export function useEmployee(id: string | undefined) {
  return useQuery({
    queryKey: EMPLOYEE_KEYS.detail(id || ''),
    queryFn: () => employeeApi.getById(id!),
    enabled: Boolean(id),
    staleTime: 60 * 1000,
  });
}

export function useEmployeeDocuments(employeeId: string | undefined) {
  return useQuery({
    queryKey: EMPLOYEE_KEYS.documents(employeeId || ''),
    queryFn: () => employeeApi.getDocuments(employeeId!),
    enabled: Boolean(employeeId),
  });
}

export function useEmployeeHistory(employeeId: string | undefined) {
  return useQuery({
    queryKey: EMPLOYEE_KEYS.history(employeeId || ''),
    queryFn: () => employeeApi.getHistory(employeeId!),
    enabled: Boolean(employeeId),
  });
}

export function useCreateEmployee() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (data: CreateEmployeeInput) => employeeApi.create(data),
    onSuccess: (newEmp) => {
      queryClient.invalidateQueries({ queryKey: EMPLOYEE_KEYS.lists() });
      toast.success(`Employee ${newEmp.firstName} ${newEmp.lastName} registered successfully`);
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to register employee');
    },
  });
}

export function useUpdateEmployee() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, data }: { id: string; data: Partial<UpdateEmployeeInput> }) =>
      employeeApi.update(id, data),
    onSuccess: (updatedEmp) => {
      queryClient.invalidateQueries({ queryKey: EMPLOYEE_KEYS.lists() });
      queryClient.invalidateQueries({ queryKey: EMPLOYEE_KEYS.detail(updatedEmp.id) });
      toast.success(`Updated profile for ${updatedEmp.firstName} ${updatedEmp.lastName}`);
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to update employee');
    },
  });
}

export function useUpdateEmployeeStatus() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, status, reason }: { id: string; status: EmploymentStatus; reason?: string }) =>
      employeeApi.updateStatus(id, status, reason),
    onSuccess: (updatedEmp) => {
      queryClient.invalidateQueries({ queryKey: EMPLOYEE_KEYS.lists() });
      queryClient.invalidateQueries({ queryKey: EMPLOYEE_KEYS.detail(updatedEmp.id) });
      queryClient.invalidateQueries({ queryKey: EMPLOYEE_KEYS.history(updatedEmp.id) });
      toast.success(`Employment status updated to ${updatedEmp.status}`);
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to update employee status');
    },
  });
}

export function useUploadEmployeeDocument(employeeId: string | undefined) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ documentType, file }: { documentType: string; file: File }) =>
      employeeApi.uploadDocument(employeeId!, documentType, file),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: EMPLOYEE_KEYS.documents(employeeId || '') });
      toast.success('Document uploaded securely');
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to upload document');
    },
  });
}

export function useVerifyEmployeeDocument(employeeId: string | undefined) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      documentId,
      verificationStatus,
      remarks,
    }: {
      documentId: string;
      verificationStatus: 'VERIFIED' | 'REJECTED';
      remarks?: string;
    }) => employeeApi.verifyDocument(documentId, verificationStatus, remarks),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: EMPLOYEE_KEYS.documents(employeeId || '') });
      toast.success('Document verification status updated');
    },
    onError: (err: ApiError) => {
      toast.error(err.message || 'Failed to verify document');
    },
  });
}
