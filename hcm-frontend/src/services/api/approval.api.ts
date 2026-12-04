import { apiClient, unwrapData, unwrapPaged } from './client';
import { ApprovalItem, ApprovalActionInput, AuditLogEntry } from '@/types/approval.types';
import { ApiResponse, PaginatedResponse, PaginationParams } from '@/types/common.types';

export const approvalApi = {
  getPending: async (params?: PaginationParams & { category?: string }): Promise<PaginatedResponse<ApprovalItem>> => {
    const response = await apiClient.get<ApiResponse<PaginatedResponse<ApprovalItem>> | PaginatedResponse<ApprovalItem>>(
      '/approvals/pending',
      { params }
    );
    return unwrapPaged(response.data);
  },

  actOnApproval: async (data: ApprovalActionInput): Promise<ApprovalItem> => {
    const endpoint =
      data.action === 'APPROVE'
        ? `/approvals/${data.approvalId}/approve`
        : `/approvals/${data.approvalId}/reject`;
    const response = await apiClient.post<ApiResponse<ApprovalItem> | ApprovalItem>(endpoint, {
      reason: data.reason,
      remarks: data.reason,
    });
    return unwrapData(response.data);
  },

  getAuditTrail: async (params?: PaginationParams & { entityType?: string; entityId?: string }): Promise<PaginatedResponse<AuditLogEntry>> => {
    const response = await apiClient.get<ApiResponse<PaginatedResponse<AuditLogEntry>> | PaginatedResponse<AuditLogEntry>>(
      '/approvals/audit-trail',
      { params }
    );
    return unwrapPaged(response.data);
  },
};
