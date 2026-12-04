export type ApprovalCategory =
  | 'ONBOARDING'
  | 'DOCUMENT_VERIFICATION'
  | 'SALARY_MODIFICATION'
  | 'PAYROLL'
  | 'ASSET'
  | 'ASSET_ALLOCATION'
  | 'ASSET_RETURN';

export type ApprovalStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED';

export interface ApprovalItem {
  id: string;
  category: ApprovalCategory;
  requestType?: string;
  title: string;
  description: string;
  requesterName: string;
  requesterRole: string;
  requestedAt: string;
  status: ApprovalStatus;
  targetEntityId?: string;
  metadata?: Record<string, unknown>;
  decisionBy?: string;
  decisionAt?: string;
  decisionReason?: string;
}

export interface ApprovalActionInput {
  approvalId: string;
  action: 'APPROVE' | 'REJECT';
  reason?: string;
}

export interface AuditLogEntry {
  id: string;
  action: string;
  actorName: string;
  actorRole: string;
  entityType: string;
  entityId?: string;
  details: string;
  ipAddress?: string;
  createdAt?: string;
  timestamp?: string;
}
