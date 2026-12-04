export interface PipelineTaskStatus {
  taskId: string;
  title: string;
  assignedDepartment: string;
  ownerRole: string;
  status: string;
  completed: boolean;
  dueDate?: string;
  slaDueAt?: string;
  overdueSla: boolean;
  blocked: boolean;
  blockingReason?: string;
  dependsOnTaskIds: string[];
}

export interface OnboardingPipelineCard {
  onboardingId: string;
  candidateName: string;
  department: string;
  designation: string;
  status: string;
  expectedJoiningDate?: string;
  progressPercent: number;
  readinessScore: number;
  totalTasks: number;
  completedTasks: number;
  overdueTasks: number;
  blockedTasks: number;
  primaryBlockingDepartment?: string;
  blockingSummary?: string;
  tasks: PipelineTaskStatus[];
}

export interface DepartmentBlockerSummary {
  department: string;
  pendingTasks: number;
  blockedTasks: number;
  overdueTasks: number;
}

export interface LifecycleOverview {
  averageReadinessScore: number;
  activePipelines: number;
  overdueSlaCount: number;
  blockedTasksCount: number;
  pendingTransfersCount: number;
  blockedExitsCount: number;
  blockingDepartments: DepartmentBlockerSummary[];
  pipelines: OnboardingPipelineCard[];
}

export interface EmployeeTransfer {
  id: string;
  employeeId: string;
  employeeCode: string;
  employeeName: string;
  changeType: 'TRANSFER' | 'PROMOTION' | 'TRANSFER_AND_PROMOTION';
  fromDepartment: string;
  toDepartment: string;
  fromDesignation: string;
  toDesignation: string;
  effectiveDate: string;
  reason: string;
  status: 'PENDING' | 'APPROVED' | 'COMPLETED' | 'REJECTED';
  requestedBy: string;
  approvedBy?: string;
  approvedAt?: string;
  createdAt: string;
}

export interface AssetRecoveryItem {
  id: string;
  assetId: string;
  assetTag: string;
  assetName: string;
  serialNumber?: string;
  recoveryStatus: 'PENDING_RETURN' | 'RETURNED' | 'LOST' | 'DAMAGED' | 'WRITTEN_OFF';
  conditionNotes?: string;
  verifiedBy?: string;
  verifiedAt?: string;
}

export interface EmployeeExit {
  id: string;
  employeeId: string;
  employeeCode: string;
  employeeName: string;
  exitType: 'RESIGNATION' | 'TERMINATION' | 'RETIREMENT' | 'CONTRACT_END';
  resignationDate: string;
  lastWorkingDay: string;
  reason: string;
  status: string;
  assetClearanceStatus: 'PENDING' | 'BLOCKED' | 'CLEARED' | 'EXCEPTION_APPROVED';
  clearanceExceptionReason?: string;
  initiatedBy: string;
  approvedBy?: string;
  approvedAt?: string;
  createdAt: string;
  assetRecoveries: AssetRecoveryItem[];
}

export interface VarianceAlert {
  id: string;
  employeeId: string;
  employeeCode: string;
  employeeName: string;
  department?: string;
  payrollRunId?: string;
  period: string;
  alertType: string;
  severity: 'INFO' | 'WARNING' | 'CRITICAL';
  previousAmount: number;
  newAmount: number;
  variancePercent: number;
  explanation: string;
  modifiedBy?: string;
  approvalStatus: string;
  acknowledged: boolean;
  acknowledgedBy?: string;
  createdAt: string;
}

export interface PayrollSimulation {
  id: string;
  employeeId: string;
  employeeCode: string;
  employeeName: string;
  basePeriod?: string;
  currentGross: number;
  simulatedGross: number;
  currentNet: number;
  simulatedNet: number;
  deltaNet: number;
  variancePercent: number;
  explanation: string;
  requiresFinanceReview: boolean;
  simulatedBy: string;
  createdAt: string;
}

export interface PayrollIntelligenceOverview {
  unacknowledgedAlerts: number;
  criticalAlerts: number;
  simulationsRun: number;
  alerts: VarianceAlert[];
  recentSimulations: PayrollSimulation[];
}

export interface AssetHealthItem {
  assetId: string;
  assetTag: string;
  name: string;
  category?: string;
  status: string;
  assignedEmployeeName?: string;
  purchaseDate?: string;
  warrantyExpiry?: string;
  warrantyAlertState: 'HEALTHY' | 'EXPIRING_SOON' | 'EXPIRED' | 'UNKNOWN';
  purchaseCost: number;
  currentBookValue: number;
  accumulatedDepreciation: number;
  monthlyDepreciation: number;
  totalRepairCost: number;
  maintenanceCount: number;
  totalCostOfOwnership: number;
  replacementAdvice: string;
}

export interface AssetIntelligenceOverview {
  totalTrackedAssets: number;
  warrantyExpiringOrExpiredCount: number;
  highTcoAssetsCount: number;
  pendingExitRecoveriesCount: number;
  totalPurchaseValue: number;
  totalCurrentBookValue: number;
  totalAccumulatedDepreciation: number;
  totalMaintenanceSpend: number;
  assets: AssetHealthItem[];
}

export interface SkillCatalogItem {
  id: string;
  code: string;
  name: string;
  category: string;
  description?: string;
}

export interface EmployeeSkillItem {
  id: string;
  skillId: string;
  skillCode?: string;
  skillName: string;
  category?: string;
  proficiencyLevel: 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED' | 'EXPERT';
  yearsExperience: number;
  targetInterest: boolean;
}

export interface EmployeeCertification {
  id: string;
  employeeId: string;
  title: string;
  issuingOrg: string;
  credentialId?: string;
  issuedDate: string;
  expiryDate?: string;
  verified: boolean;
}

export interface DepartmentSkillSummary {
  department: string;
  employeeCount: number;
  skillAssignments: number;
  topSkills: string[];
  skillGaps: string[];
}

export interface OpportunityMatchRecommendation {
  opportunityId: string;
  title: string;
  targetRole: string;
  departmentName: string;
  matchScorePercent: number;
  matchedSkills: string[];
  missingOrGapSkills: string[];
  learningPathSummary: string;
  explanation: string;
}

export interface WorkforceSkillsOverview {
  catalogCount: number;
  totalSkillAssignments: number;
  totalCertifications: number;
  departmentMatrix: DepartmentSkillSummary[];
  sampleRecommendations: OpportunityMatchRecommendation[];
}

export interface ComplianceAuditLog {
  id: string;
  action: string;
  actorId?: string;
  actorName: string;
  actorRole?: string;
  entityType: string;
  entityId?: string;
  details?: string;
  ipAddress?: string;
  correlationId?: string;
  previousValue?: string;
  newValue?: string;
  reason?: string;
  checksumSha256?: string;
  prevChecksumSha256?: string;
  createdAt: string;
}

export interface ChainIntegrityReport {
  valid: boolean;
  totalLogs: number;
  chainedLogs: number;
  legacyUnhashedLogs: number;
  brokenEntryIds: string[];
  latestChecksumSha256?: string;
  message: string;
}

export interface ComplianceSummary {
  integrity: ChainIntegrityReport;
  pendingOutboxEvents: number;
  failedOutboxEvents: number;
  processedOutboxEvents: number;
}

export interface DomainOutboxEvent {
  id: string;
  eventType: string;
  aggregateType: string;
  aggregateId: string;
  idempotencyKey: string;
  correlationId?: string;
  payloadJson: string;
  status: 'PENDING' | 'RETRY' | 'PROCESSED' | 'FAILED';
  retryCount: number;
  maxRetries: number;
  nextAttemptAt: string;
  lastError?: string;
  processedAt?: string;
  createdAt: string;
}
