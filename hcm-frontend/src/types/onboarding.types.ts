import { Department } from './employee.types';

export type OnboardingStatus =
  | 'PENDING'
  | 'IN_PROGRESS'
  | 'PENDING_APPROVAL'
  | 'COMPLETED'
  | 'REJECTED';

export type TaskOwnerRole = 'HR' | 'IT' | 'FINANCE' | 'EMPLOYEE';

export interface OnboardingTask {
  id: string;
  title: string;
  description: string;
  ownerRole: TaskOwnerRole;
  isCompleted: boolean;
  completedAt?: string;
  completedBy?: string;
  dueDate: string;
  required: boolean;
}

export interface OnboardingRecord {
  id: string;
  candidateName: string;
  email: string;
  phone: string;
  department: Department;
  designation: string;
  offerDate: string;
  expectedJoiningDate: string;
  status: OnboardingStatus;
  progressPercent: number;
  tasks: OnboardingTask[];
  hrApprovalStatus?: 'PENDING' | 'APPROVED' | 'REJECTED';
  hrApprovalNotes?: string;
  approvedAt?: string;
  employeeId?: string; // Assigned once onboarded
  createdAt: string;
}

export interface CreateOnboardingInput {
  candidateName: string;
  email: string;
  phone: string;
  department: Department;
  designation: string;
  expectedJoiningDate: string;
  notes?: string;
}

