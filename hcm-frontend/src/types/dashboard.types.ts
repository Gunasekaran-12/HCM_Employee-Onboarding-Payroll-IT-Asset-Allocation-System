export interface DashboardStats {
  totalEmployees: number;
  activeEmployees: number;
  probationEmployees: number;
  onLeaveEmployees?: number;
  pendingOnboardingCount: number;
  completedOnboardingCount?: number;
  pendingApprovalsCount: number;
  pendingPayrollApprovalsCount?: number;
  currentMonthPayrollTotal: number;
  totalAssetsCount?: number;
  availableAssetsCount: number;
  allocatedAssetsCount: number;
  departmentBreakdown: Array<{
    department: string;
    count: number;
    headcountBudget?: number;
  }>;
  monthlyPayrollTrends: Array<{
    month: string;
    grossPay: number;
    netPay: number;
  }>;
  assetDistribution?: Array<{
    status: string;
    count: number;
  }>;
  recentActivity: Array<{
    id: string;
    title: string;
    category: string;
    timestamp: string;
    user: string;
  }>;
}
