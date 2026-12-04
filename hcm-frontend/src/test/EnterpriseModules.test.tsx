import { render, screen } from '@testing-library/react';
import { describe, it, expect, vi } from 'vitest';
import { MemoryRouter } from 'react-router-dom';
import { LifecycleControlTowerPage } from '@/pages/enterprise/LifecycleControlTowerPage';
import { PayrollIntelligencePage } from '@/pages/enterprise/PayrollIntelligencePage';
import { AssetIntelligencePage } from '@/pages/enterprise/AssetIntelligencePage';
import { WorkforceIntelligencePage } from '@/pages/enterprise/WorkforceIntelligencePage';
import { ComplianceCenterPage } from '@/pages/enterprise/ComplianceCenterPage';

vi.mock('@/features/auth/AuthContext', () => ({
  useAuth: () => ({
    user: { id: 'u1', email: 'superadmin@company.com', role: 'SUPER_ADMIN', firstName: 'Arun', lastName: 'Kumar' },
    hasAnyRole: () => true,
  }),
}));

vi.mock('@/hooks/useEmployees', () => ({
  useEmployees: () => ({ data: { content: [{ id: 'e1', employeeCode: 'EMP-1001', firstName: 'Rahul', lastName: 'Sharma' }] } }),
}));

vi.mock('@/hooks/useEnterprise', () => ({
  useLifecycleOverview: () => ({
    isLoading: false,
    error: null,
    refetch: vi.fn(),
    data: {
      averageReadinessScore: 84,
      activePipelines: 2,
      overdueSlaCount: 1,
      blockedTasksCount: 1,
      pendingTransfersCount: 1,
      blockedExitsCount: 1,
      blockingDepartments: [{ department: 'IT & Infrastructure', pendingTasks: 3, blockedTasks: 1, overdueTasks: 1 }],
      pipelines: [
        {
          onboardingId: 'ob-1',
          candidateName: 'Kavita Reddy',
          department: 'Engineering',
          designation: 'Senior Engineer',
          status: 'IN_PROGRESS',
          progressPercent: 70,
          readinessScore: 76,
          totalTasks: 10,
          completedTasks: 7,
          overdueTasks: 1,
          blockedTasks: 1,
          blockingSummary: '1 blocked, 1 overdue SLA task(s)',
          tasks: [
            {
              taskId: 't1',
              title: 'Account activation',
              assignedDepartment: 'IT & Infrastructure',
              ownerRole: 'IT',
              status: 'PENDING',
              completed: false,
              overdueSla: true,
              blocked: true,
              blockingReason: 'Waiting on prerequisite: IT asset allocation',
              dependsOnTaskIds: ['t0'],
            },
          ],
        },
      ],
    },
  }),
  useRecalculateLifecycle: () => ({ mutate: vi.fn(), isPending: false }),
  useUpdateTaskBlocker: () => ({ mutate: vi.fn(), isPending: false }),
  usePayrollIntelligenceOverview: () => ({
    isLoading: false,
    error: null,
    refetch: vi.fn(),
    data: {
      unacknowledgedAlerts: 1,
      criticalAlerts: 0,
      simulationsRun: 1,
      alerts: [
        {
          id: 'al-1',
          employeeId: 'e1',
          employeeCode: 'EMP-1001',
          employeeName: 'Rahul Sharma',
          period: '2026-11',
          alertType: 'SALARY_SPIKE',
          severity: 'WARNING',
          previousAmount: 90000,
          newAmount: 112000,
          variancePercent: 24.44,
          explanation: 'Net pay jumped 24.44% above baseline.',
          approvalStatus: 'PENDING_FINANCE_REVIEW',
          acknowledged: false,
          createdAt: '2026-12-01T10:00:00',
        },
      ],
      recentSimulations: [
        {
          id: 'sim-1',
          employeeId: 'e1',
          employeeCode: 'EMP-1001',
          employeeName: 'Rahul Sharma',
          currentGross: 130000,
          simulatedGross: 150000,
          currentNet: 105000,
          simulatedNet: 120000,
          deltaNet: 15000,
          variancePercent: 14.29,
          explanation: 'Simulation within standard band.',
          requiresFinanceReview: false,
          simulatedBy: 'finance@company.com',
          createdAt: '2026-12-01T10:00:00',
        },
      ],
    },
  }),
  useSimulatePayroll: () => ({ mutate: vi.fn(), isPending: false }),
  useAcknowledgeVarianceAlert: () => ({ mutate: vi.fn(), isPending: false }),
  useAssetIntelligenceOverview: () => ({
    isLoading: false,
    error: null,
    refetch: vi.fn(),
    data: {
      totalTrackedAssets: 4,
      warrantyExpiringOrExpiredCount: 1,
      highTcoAssetsCount: 0,
      pendingExitRecoveriesCount: 1,
      totalPurchaseValue: 400000,
      totalCurrentBookValue: 320000,
      totalAccumulatedDepreciation: 80000,
      totalMaintenanceSpend: 12000,
      assets: [
        {
          assetId: 'a1',
          assetTag: 'AST-001',
          name: 'MacBook Pro 14',
          status: 'ALLOCATED',
          warrantyAlertState: 'EXPIRING_SOON',
          purchaseCost: 180000,
          currentBookValue: 145000,
          accumulatedDepreciation: 35000,
          monthlyDepreciation: 5000,
          totalRepairCost: 0,
          maintenanceCount: 0,
          totalCostOfOwnership: 180000,
          replacementAdvice: 'Keep in service',
        },
      ],
    },
  }),
  useAllExits: () => ({ data: [] }),
  useRecalculateAssetDepreciation: () => ({ mutate: vi.fn(), isPending: false }),
  useResolveExitRecovery: () => ({ mutate: vi.fn(), isPending: false }),
  useCompleteExit: () => ({ mutate: vi.fn(), isPending: false }),
  useWorkforceSkillsOverview: () => ({
    isLoading: false,
    error: null,
    refetch: vi.fn(),
    data: {
      catalogCount: 10,
      totalSkillAssignments: 12,
      totalCertifications: 2,
      departmentMatrix: [
        {
          department: 'Engineering',
          employeeCount: 4,
          skillAssignments: 9,
          topSkills: ['Java 21 LTS (3)'],
          skillGaps: ['Oracle Cloud Infrastructure (OCI)'],
        },
      ],
      sampleRecommendations: [
        {
          opportunityId: 'op1',
          title: 'Principal Oracle Cloud Architect',
          targetRole: 'Principal Architect',
          departmentName: 'Engineering',
          matchScorePercent: 67,
          matchedSkills: ['Java 21 LTS (EXPERT)'],
          missingOrGapSkills: ['Oracle SQL & PL/SQL (Missing -> Target: EXPERT)'],
          learningPathSummary: 'Complete Oracle SQL & OCI labs',
          explanation: 'Deterministic skill-fit analysis (advisory only).',
        },
      ],
    },
  }),
  useSkillsCatalog: () => ({ data: [{ id: 'sk1', code: 'JAVA', name: 'Java 21 LTS', category: 'BACKEND' }] }),
  useUpsertEmployeeSkill: () => ({ mutate: vi.fn(), isPending: false }),
  useComplianceSummary: () => ({
    isLoading: false,
    error: null,
    refetch: vi.fn(),
    data: {
      integrity: {
        valid: true,
        totalLogs: 14,
        chainedLogs: 11,
        legacyUnhashedLogs: 3,
        brokenEntryIds: [],
        latestChecksumSha256: 'abc123def4567890abcdef',
        message: 'Verified 11 SHA-256 chained audit records.',
      },
      pendingOutboxEvents: 0,
      failedOutboxEvents: 0,
      processedOutboxEvents: 3,
    },
  }),
  useComplianceLogs: () => ({
    isLoading: false,
    data: {
      content: [
        {
          id: 'log-1',
          action: 'V3_INTELLIGENCE_INITIALIZED',
          actorName: 'SYSTEM',
          entityType: 'SYSTEM',
          checksumSha256: 'deadbeef123456',
          createdAt: '2026-12-04T10:00:00',
        },
      ],
      totalElements: 1,
      totalPages: 1,
      size: 15,
      number: 0,
      first: true,
      last: true,
      empty: false,
    },
  }),
  useOutboxEvents: () => ({ data: { content: [] } }),
  useProcessOutbox: () => ({ mutate: vi.fn(), isPending: false }),
  useRetryOutboxEvent: () => ({ mutate: vi.fn(), isPending: false }),
}));

describe('Enterprise Intelligence & Lifecycle Pages', () => {
  it('renders LifecycleControlTowerPage with readiness score and dependency blockers', () => {
    render(
      <MemoryRouter>
        <LifecycleControlTowerPage />
      </MemoryRouter>
    );
    expect(screen.getByText('Employee Lifecycle Control Tower')).toBeInTheDocument();
    expect(screen.getByText('84%')).toBeInTheDocument();
    expect(screen.getByText('Kavita Reddy')).toBeInTheDocument();
    expect(screen.getByText(/Waiting on prerequisite/i)).toBeInTheDocument();
  });

  it('renders PayrollIntelligencePage with simulation studio and explainable alerts', () => {
    render(
      <MemoryRouter>
        <PayrollIntelligencePage />
      </MemoryRouter>
    );
    expect(screen.getByText(/Payroll Intelligence & What-If Simulation/i)).toBeInTheDocument();
    expect(screen.getByText('SALARY_SPIKE')).toBeInTheDocument();
    expect(screen.getByText(/Acknowledge Review/i)).toBeInTheDocument();
  });

  it('renders AssetIntelligencePage with book value, warranty state, and exit clearance queue', () => {
    render(
      <MemoryRouter>
        <AssetIntelligencePage />
      </MemoryRouter>
    );
    expect(screen.getByText(/IT Asset Lifecycle Intelligence/i)).toBeInTheDocument();
    expect(screen.getByText('AST-001 • ALLOCATED')).toBeInTheDocument();
    expect(screen.getByText('EXPIRING_SOON')).toBeInTheDocument();
  });

  it('renders WorkforceIntelligencePage with skill matrix and explainable recommendations', () => {
    render(
      <MemoryRouter>
        <WorkforceIntelligencePage />
      </MemoryRouter>
    );
    expect(screen.getByText(/Workforce Skills Intelligence/i)).toBeInTheDocument();
    expect(screen.getByText('Principal Oracle Cloud Architect')).toBeInTheDocument();
    expect(screen.getByText('67% Skill Fit')).toBeInTheDocument();
  });

  it('renders ComplianceCenterPage with SHA-256 chain integrity verification status', () => {
    render(
      <MemoryRouter>
        <ComplianceCenterPage />
      </MemoryRouter>
    );
    expect(screen.getByText(/Compliance Evidence Center/i)).toBeInTheDocument();
    expect(screen.getByText('VERIFIED INTACT')).toBeInTheDocument();
    expect(screen.getByText('V3_INTELLIGENCE_INITIALIZED')).toBeInTheDocument();
  });
});
