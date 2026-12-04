import { apiClient, unwrapData, unwrapPaged } from './client';
import { ApiResponse, PaginatedResponse } from '@/types/common.types';
import {
  AssetHealthItem,
  AssetIntelligenceOverview,
  ChainIntegrityReport,
  ComplianceAuditLog,
  ComplianceSummary,
  DomainOutboxEvent,
  EmployeeCertification,
  EmployeeSkillItem,
  LifecycleOverview,
  OnboardingPipelineCard,
  OpportunityMatchRecommendation,
  PayrollIntelligenceOverview,
  PayrollSimulation,
  SkillCatalogItem,
  VarianceAlert,
  WorkforceSkillsOverview,
} from '@/types/enterprise.types';

export const lifecycleApi = {
  getOverview: async (): Promise<LifecycleOverview> => {
    const res = await apiClient.get<ApiResponse<LifecycleOverview> | LifecycleOverview>('/lifecycle/overview');
    return unwrapData(res.data);
  },

  getPipeline: async (onboardingId: string): Promise<OnboardingPipelineCard> => {
    const res = await apiClient.get<ApiResponse<OnboardingPipelineCard> | OnboardingPipelineCard>(
      `/lifecycle/onboarding/${onboardingId}`
    );
    return unwrapData(res.data);
  },

  addDependency: async (taskId: string, dependsOnTaskId: string): Promise<void> => {
    await apiClient.post('/lifecycle/dependencies', { taskId, dependsOnTaskId });
  },

  updateTaskBlock: async (taskId: string, blocked: boolean, blockingReason?: string): Promise<void> => {
    await apiClient.patch(`/lifecycle/tasks/${taskId}/block`, { blocked, blockingReason });
  },

  recalculate: async (): Promise<{ syncedPipelines: number }> => {
    const res = await apiClient.post<ApiResponse<{ syncedPipelines: number }> | { syncedPipelines: number }>(
      '/lifecycle/recalculate'
    );
    return unwrapData(res.data);
  },
};

export const intelligenceApi = {
  getPayrollOverview: async (): Promise<PayrollIntelligenceOverview> => {
    const res = await apiClient.get<ApiResponse<PayrollIntelligenceOverview> | PayrollIntelligenceOverview>(
      '/intelligence/payroll/overview'
    );
    return unwrapData(res.data);
  },

  simulatePayroll: async (payload: {
    employeeId: string;
    basePeriod?: string;
    proposedBasic: number;
    proposedHra: number;
    proposedAllowances: number;
    proposedBonus?: number;
    proposedPf: number;
    proposedPt: number;
    proposedTds: number;
  }): Promise<PayrollSimulation> => {
    const res = await apiClient.post<ApiResponse<PayrollSimulation> | PayrollSimulation>(
      '/intelligence/payroll/simulate',
      payload
    );
    return unwrapData(res.data);
  },

  acknowledgeAlert: async (alertId: string): Promise<VarianceAlert> => {
    const res = await apiClient.post<ApiResponse<VarianceAlert> | VarianceAlert>(
      `/intelligence/payroll/alerts/${alertId}/acknowledge`
    );
    return unwrapData(res.data);
  },

  getAssetOverview: async (): Promise<AssetIntelligenceOverview> => {
    const res = await apiClient.get<ApiResponse<AssetIntelligenceOverview> | AssetIntelligenceOverview>(
      '/intelligence/assets/overview'
    );
    return unwrapData(res.data);
  },

  recalculateAssetDepreciation: async (
    assetId: string,
    usefulLifeMonths: number,
    salvageValue: number
  ): Promise<AssetHealthItem> => {
    const res = await apiClient.post<ApiResponse<AssetHealthItem> | AssetHealthItem>(
      `/intelligence/assets/${assetId}/depreciation`,
      { usefulLifeMonths, salvageValue }
    );
    return unwrapData(res.data);
  },

  getSkillsCatalog: async (): Promise<SkillCatalogItem[]> => {
    const res = await apiClient.get<ApiResponse<SkillCatalogItem[]> | SkillCatalogItem[]>(
      '/intelligence/skills/catalog'
    );
    return unwrapData(res.data);
  },

  getSkillsOverview: async (): Promise<WorkforceSkillsOverview> => {
    const res = await apiClient.get<ApiResponse<WorkforceSkillsOverview> | WorkforceSkillsOverview>(
      '/intelligence/skills/overview'
    );
    return unwrapData(res.data);
  },

  getEmployeeSkills: async (employeeId: string): Promise<EmployeeSkillItem[]> => {
    const res = await apiClient.get<ApiResponse<EmployeeSkillItem[]> | EmployeeSkillItem[]>(
      `/intelligence/skills/employees/${employeeId}`
    );
    return unwrapData(res.data);
  },

  upsertEmployeeSkill: async (payload: {
    employeeId: string;
    skillId: string;
    proficiencyLevel: string;
    yearsExperience: number;
    targetInterest: boolean;
  }): Promise<EmployeeSkillItem> => {
    const res = await apiClient.post<ApiResponse<EmployeeSkillItem> | EmployeeSkillItem>(
      '/intelligence/skills/employees',
      payload
    );
    return unwrapData(res.data);
  },

  getEmployeeCertifications: async (employeeId: string): Promise<EmployeeCertification[]> => {
    const res = await apiClient.get<ApiResponse<EmployeeCertification[]> | EmployeeCertification[]>(
      `/intelligence/skills/employees/${employeeId}/certifications`
    );
    return unwrapData(res.data);
  },

  addCertification: async (payload: {
    employeeId: string;
    title: string;
    issuingOrg: string;
    credentialId?: string;
    issuedDate: string;
    expiryDate?: string;
  }): Promise<EmployeeCertification> => {
    const res = await apiClient.post<ApiResponse<EmployeeCertification> | EmployeeCertification>(
      '/intelligence/skills/certifications',
      payload
    );
    return unwrapData(res.data);
  },

  getRecommendations: async (employeeId: string): Promise<OpportunityMatchRecommendation[]> => {
    const res = await apiClient.get<
      ApiResponse<OpportunityMatchRecommendation[]> | OpportunityMatchRecommendation[]
    >(`/intelligence/skills/employees/${employeeId}/recommendations`);
    return unwrapData(res.data);
  },
};

export const complianceApi = {
  getSummary: async (): Promise<ComplianceSummary> => {
    const res = await apiClient.get<ApiResponse<ComplianceSummary> | ComplianceSummary>('/compliance/summary');
    return unwrapData(res.data);
  },

  verifyChain: async (): Promise<ChainIntegrityReport> => {
    const res = await apiClient.get<ApiResponse<ChainIntegrityReport> | ChainIntegrityReport>(
      '/compliance/verify-chain'
    );
    return unwrapData(res.data);
  },

  getLogs: async (params?: {
    entityType?: string;
    action?: string;
    actor?: string;
    correlationId?: string;
    page?: number;
    size?: number;
  }): Promise<PaginatedResponse<ComplianceAuditLog>> => {
    const res = await apiClient.get<
      ApiResponse<PaginatedResponse<ComplianceAuditLog>> | PaginatedResponse<ComplianceAuditLog>
    >('/compliance/logs', { params });
    return unwrapPaged(res.data);
  },

  exportCsv: async (params?: {
    entityType?: string;
    action?: string;
    actor?: string;
    correlationId?: string;
  }): Promise<Blob> => {
    const res = await apiClient.get('/compliance/export', { params, responseType: 'blob' });
    return res.data;
  },

  getOutboxEvents: async (params?: {
    status?: string;
    page?: number;
    size?: number;
  }): Promise<PaginatedResponse<DomainOutboxEvent>> => {
    const res = await apiClient.get<
      ApiResponse<PaginatedResponse<DomainOutboxEvent>> | PaginatedResponse<DomainOutboxEvent>
    >('/compliance/events', { params });
    return unwrapPaged(res.data);
  },

  processOutbox: async (): Promise<{ processedCount: number }> => {
    const res = await apiClient.post<ApiResponse<{ processedCount: number }> | { processedCount: number }>(
      '/compliance/events/process'
    );
    return unwrapData(res.data);
  },

  retryOutboxEvent: async (id: string): Promise<DomainOutboxEvent> => {
    const res = await apiClient.post<ApiResponse<DomainOutboxEvent> | DomainOutboxEvent>(
      `/compliance/events/${id}/retry`
    );
    return unwrapData(res.data);
  },
};
