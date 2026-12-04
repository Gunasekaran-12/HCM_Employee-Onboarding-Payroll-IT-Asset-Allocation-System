import { apiClient, unwrapData, unwrapPaged } from './client';
import {
  Employee,
  CreateEmployeeInput,
  UpdateEmployeeInput,
  EmployeeFilterParams,
  EmploymentStatus,
  EmployeeDocument,
  EmployeeHistoryEntry,
} from '@/types/employee.types';
import { EmployeeExit, EmployeeTransfer } from '@/types/enterprise.types';
import { ApiResponse, PaginatedResponse } from '@/types/common.types';

export const employeeApi = {
  getAll: async (params?: EmployeeFilterParams): Promise<PaginatedResponse<Employee>> => {
    const response = await apiClient.get<ApiResponse<PaginatedResponse<Employee>> | PaginatedResponse<Employee>>(
      '/employees',
      { params }
    );
    return unwrapPaged(response.data);
  },

  getById: async (id: string): Promise<Employee> => {
    const response = await apiClient.get<ApiResponse<Employee> | Employee>(`/employees/${id}`);
    return unwrapData(response.data);
  },

  create: async (data: CreateEmployeeInput): Promise<Employee> => {
    const response = await apiClient.post<ApiResponse<Employee> | Employee>('/employees', data);
    return unwrapData(response.data);
  },

  update: async (id: string, data: Partial<UpdateEmployeeInput>): Promise<Employee> => {
    const response = await apiClient.put<ApiResponse<Employee> | Employee>(`/employees/${id}`, data);
    return unwrapData(response.data);
  },

  updateStatus: async (id: string, status: EmploymentStatus, reason?: string): Promise<Employee> => {
    const response = await apiClient.patch<ApiResponse<Employee> | Employee>(`/employees/${id}/status`, {
      status,
      reason,
    });
    return unwrapData(response.data);
  },

  delete: async (id: string): Promise<void> => {
    await apiClient.delete(`/employees/${id}`);
  },

  getHistory: async (id: string): Promise<EmployeeHistoryEntry[]> => {
    const response = await apiClient.get<ApiResponse<EmployeeHistoryEntry[]> | EmployeeHistoryEntry[]>(`/employees/${id}/history`);
    return unwrapData(response.data);
  },

  getDocuments: async (id: string): Promise<EmployeeDocument[]> => {
    const response = await apiClient.get<ApiResponse<EmployeeDocument[]> | EmployeeDocument[]>(`/employees/${id}/documents`);
    return unwrapData(response.data);
  },

  uploadDocument: async (employeeId: string, documentType: string, file: File): Promise<EmployeeDocument> => {
    const formData = new FormData();
    formData.append('documentType', documentType);
    formData.append('file', file);
    const response = await apiClient.post<ApiResponse<EmployeeDocument> | EmployeeDocument>(
      `/employees/${employeeId}/documents`,
      formData,
      { headers: { 'Content-Type': 'multipart/form-data' } }
    );
    return unwrapData(response.data);
  },

  verifyDocument: async (documentId: string, verificationStatus: 'VERIFIED' | 'REJECTED', remarks?: string): Promise<EmployeeDocument> => {
    const response = await apiClient.patch<ApiResponse<EmployeeDocument> | EmployeeDocument>(
      `/employees/documents/${documentId}/verify`,
      { verificationStatus, remarks }
    );
    return unwrapData(response.data);
  },

  downloadDocument: async (documentId: string): Promise<Blob> => {
    const response = await apiClient.get(`/employees/documents/${documentId}/download`, {
      responseType: 'blob',
    });
    return response.data;
  },

  getTransfers: async (employeeId: string): Promise<EmployeeTransfer[]> => {
    const response = await apiClient.get<ApiResponse<EmployeeTransfer[]> | EmployeeTransfer[]>(
      `/employees/${employeeId}/transfers`
    );
    return unwrapData(response.data);
  },

  createTransfer: async (
    employeeId: string,
    payload: {
      changeType: string;
      targetDepartment: string;
      targetDesignation: string;
      effectiveDate?: string;
      reason: string;
      approveImmediately?: boolean;
    }
  ): Promise<EmployeeTransfer> => {
    const response = await apiClient.post<ApiResponse<EmployeeTransfer> | EmployeeTransfer>(
      `/employees/${employeeId}/transfers`,
      payload
    );
    return unwrapData(response.data);
  },

  approveTransfer: async (transferId: string): Promise<EmployeeTransfer> => {
    const response = await apiClient.post<ApiResponse<EmployeeTransfer> | EmployeeTransfer>(
      `/employees/transfers/${transferId}/approve`
    );
    return unwrapData(response.data);
  },

  getAllExits: async (): Promise<EmployeeExit[]> => {
    const response = await apiClient.get<ApiResponse<EmployeeExit[]> | EmployeeExit[]>('/employees/exits');
    return unwrapData(response.data);
  },

  getEmployeeExits: async (employeeId: string): Promise<EmployeeExit[]> => {
    const response = await apiClient.get<ApiResponse<EmployeeExit[]> | EmployeeExit[]>(
      `/employees/${employeeId}/exits`
    );
    return unwrapData(response.data);
  },

  initiateExit: async (
    employeeId: string,
    payload: { exitType: string; resignationDate?: string; lastWorkingDay: string; reason: string }
  ): Promise<EmployeeExit> => {
    const response = await apiClient.post<ApiResponse<EmployeeExit> | EmployeeExit>(
      `/employees/${employeeId}/exits`,
      payload
    );
    return unwrapData(response.data);
  },

  resolveExitAssetRecovery: async (
    exitId: string,
    assetId: string,
    payload: { recoveryStatus: string; returnCondition?: string; conditionNotes?: string }
  ): Promise<EmployeeExit> => {
    const response = await apiClient.patch<ApiResponse<EmployeeExit> | EmployeeExit>(
      `/employees/exits/${exitId}/recoveries/${assetId}`,
      payload
    );
    return unwrapData(response.data);
  },

  completeExit: async (
    exitId: string,
    payload?: { clearanceExceptionReason?: string; notes?: string }
  ): Promise<EmployeeExit> => {
    const response = await apiClient.post<ApiResponse<EmployeeExit> | EmployeeExit>(
      `/employees/exits/${exitId}/complete`,
      payload || {}
    );
    return unwrapData(response.data);
  },
};
