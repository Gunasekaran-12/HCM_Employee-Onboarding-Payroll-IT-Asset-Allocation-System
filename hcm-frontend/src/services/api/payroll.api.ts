import { apiClient, unwrapData, unwrapPaged } from './client';
import {
  PayrollRun,
  PayrollRecord,
  CreatePayrollRunInput,
  SalaryStructure,
  EmployeeSalaryHistory,
  ConfigureSalaryInput,
} from '@/types/payroll.types';
import { ApiResponse, PaginatedResponse, PaginationParams } from '@/types/common.types';

export const payrollApi = {
  getStructures: async (): Promise<SalaryStructure[]> => {
    const response = await apiClient.get<ApiResponse<SalaryStructure[]> | SalaryStructure[]>('/payroll/structures');
    return unwrapData(response.data);
  },

  configureSalary: async (data: ConfigureSalaryInput): Promise<EmployeeSalaryHistory> => {
    const response = await apiClient.post<ApiResponse<EmployeeSalaryHistory> | EmployeeSalaryHistory>('/payroll/salaries', data);
    return unwrapData(response.data);
  },

  getSalaryHistory: async (employeeId: string): Promise<EmployeeSalaryHistory[]> => {
    const response = await apiClient.get<ApiResponse<EmployeeSalaryHistory[]> | EmployeeSalaryHistory[]>(
      `/payroll/salaries/${employeeId}/history`
    );
    return unwrapData(response.data);
  },

  getRuns: async (params?: PaginationParams): Promise<PaginatedResponse<PayrollRun>> => {
    const response = await apiClient.get<ApiResponse<PaginatedResponse<PayrollRun>> | PaginatedResponse<PayrollRun>>(
      '/payroll/runs',
      { params }
    );
    return unwrapPaged(response.data);
  },

  getRecords: async (params?: PaginationParams & { period?: string; employeeId?: string }): Promise<PaginatedResponse<PayrollRecord>> => {
    const response = await apiClient.get<ApiResponse<PaginatedResponse<PayrollRecord>> | PaginatedResponse<PayrollRecord>>(
      '/payroll/payslips',
      { params }
    );
    return unwrapPaged(response.data);
  },

  createRun: async (data: CreatePayrollRunInput): Promise<PayrollRun> => {
    const response = await apiClient.post<ApiResponse<PayrollRun> | PayrollRun>('/payroll/runs', data);
    return unwrapData(response.data);
  },

  processRun: async (runId: string): Promise<PayrollRun> => {
    const response = await apiClient.post<ApiResponse<PayrollRun> | PayrollRun>(`/payroll/runs/${runId}/process`);
    return unwrapData(response.data);
  },

  approveRun: async (runId: string, comments?: string): Promise<PayrollRun> => {
    const response = await apiClient.post<ApiResponse<PayrollRun> | PayrollRun>(`/payroll/runs/${runId}/approve`, {
      comments,
    });
    return unwrapData(response.data);
  },

  rejectRun: async (runId: string, comments?: string): Promise<PayrollRun> => {
    const response = await apiClient.post<ApiResponse<PayrollRun> | PayrollRun>(`/payroll/runs/${runId}/reject`, {
      comments,
    });
    return unwrapData(response.data);
  },

  getPayslip: async (recordId: string): Promise<PayrollRecord> => {
    const response = await apiClient.get<ApiResponse<PayrollRecord> | PayrollRecord>(`/payroll/payslips/${recordId}`);
    return unwrapData(response.data);
  },

  downloadPayslipPdf: async (recordId: string): Promise<Blob> => {
    const response = await apiClient.get(`/payroll/payslips/${recordId}/download`, {
      responseType: 'blob',
    });
    return response.data;
  },
};
