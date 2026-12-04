import { Department, EmploymentStatus, EmploymentType } from '@/types/employee.types';
import { AssetCondition, AssetType } from '@/types/asset.types';
import { Role } from '@/types/auth.types';

export const APP_NAME = 'HCM Enterprise';
export const APP_SUBTITLE = 'Oracle-Oriented Human Capital Management Platform';

export const ROLES: Record<Role, { name: string; description: string; badgeColor: string }> = {
  SUPER_ADMIN: {
    name: 'Super Administrator',
    description: 'Platform-wide governance, user provisioning, RBAC policies, and audits',
    badgeColor: 'bg-purple-100 text-purple-800 border-purple-200',
  },
  HR_ADMIN: {
    name: 'HR Administrator',
    description: 'Employee lifecycle management, onboarding initiation, document verification',
    badgeColor: 'bg-blue-100 text-blue-800 border-blue-200',
  },
  HR_MANAGER: {
    name: 'HR Manager',
    description: 'Approves candidate onboarding and workforce status changes',
    badgeColor: 'bg-sky-100 text-sky-800 border-sky-200',
  },
  FINANCE_ADMIN: {
    name: 'Finance Administrator',
    description: 'Configures salary structures and executes payroll processing',
    badgeColor: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  },
  FINANCE_MANAGER: {
    name: 'Finance Manager',
    description: 'Reviews and authorizes payroll disbursements',
    badgeColor: 'bg-teal-100 text-teal-800 border-teal-200',
  },
  IT_ADMIN: {
    name: 'IT Administrator',
    description: 'Governs IT hardware inventory, allocations, and repairs',
    badgeColor: 'bg-amber-100 text-amber-800 border-amber-200',
  },
  IT_SUPPORT: {
    name: 'IT Support',
    description: 'Allocates, returns, and services company IT assets',
    badgeColor: 'bg-orange-100 text-orange-800 border-orange-200',
  },
  EMPLOYEE: {
    name: 'Employee',
    description: 'Self-service profile, payslip access, and assigned hardware overview',
    badgeColor: 'bg-slate-100 text-slate-800 border-slate-200',
  },
};

export const HR_ROLES: Role[] = ['SUPER_ADMIN', 'HR_ADMIN', 'HR_MANAGER'];
export const FINANCE_ROLES: Role[] = ['SUPER_ADMIN', 'FINANCE_ADMIN', 'FINANCE_MANAGER'];
export const IT_ROLES: Role[] = ['SUPER_ADMIN', 'IT_ADMIN', 'IT_SUPPORT'];
export const MANAGEMENT_ROLES: Role[] = [
  'SUPER_ADMIN',
  'HR_ADMIN',
  'HR_MANAGER',
  'FINANCE_ADMIN',
  'FINANCE_MANAGER',
  'IT_ADMIN',
];

export const DEPARTMENTS: Array<{ value: Department; label: string }> = [
  { value: 'ENGINEERING', label: 'Engineering' },
  { value: 'PRODUCT', label: 'Product' },
  { value: 'HUMAN_RESOURCES', label: 'Human Resources' },
  { value: 'FINANCE', label: 'Finance' },
  { value: 'OPERATIONS', label: 'Operations' },
  { value: 'SALES', label: 'Sales' },
  { value: 'MARKETING', label: 'Marketing' },
  { value: 'IT_SUPPORT', label: 'IT & Infrastructure' },
];

export const EMPLOYMENT_STATUSES: Array<{ value: EmploymentStatus; label: string; color: string }> = [
  { value: 'ACTIVE', label: 'Active', color: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  { value: 'PENDING_APPROVAL', label: 'Pending Approval', color: 'bg-amber-50 text-amber-700 border-amber-200' },
  { value: 'APPROVED', label: 'Approved', color: 'bg-sky-50 text-sky-700 border-sky-200' },
  { value: 'PROBATION', label: 'Probation', color: 'bg-amber-50 text-amber-700 border-amber-200' },
  { value: 'ON_LEAVE', label: 'On Leave', color: 'bg-blue-50 text-blue-700 border-blue-200' },
  { value: 'INACTIVE', label: 'Inactive', color: 'bg-slate-50 text-slate-700 border-slate-200' },
  { value: 'TERMINATED', label: 'Terminated', color: 'bg-rose-50 text-rose-700 border-rose-200' },
];

export const EMPLOYMENT_TYPES: Array<{ value: EmploymentType; label: string }> = [
  { value: 'FULL_TIME', label: 'Full Time' },
  { value: 'PART_TIME', label: 'Part Time' },
  { value: 'CONTRACT', label: 'Contract' },
  { value: 'INTERN', label: 'Intern' },
];

export const ASSET_TYPES: Array<{ value: AssetType; label: string }> = [
  { value: 'LAPTOP', label: 'Laptop' },
  { value: 'DESKTOP', label: 'Desktop' },
  { value: 'MONITOR', label: 'Monitor' },
  { value: 'KEYBOARD', label: 'Keyboard' },
  { value: 'MOUSE', label: 'Mouse' },
  { value: 'MOBILE_PHONE', label: 'Mobile Phone' },
  { value: 'HEADSET', label: 'Headset' },
  { value: 'ID_CARD', label: 'ID Card' },
  { value: 'OTHER', label: 'Other Equipment' },
];

export const ASSET_CONDITIONS: Array<{ value: AssetCondition; label: string }> = [
  { value: 'NEW', label: 'Brand New' },
  { value: 'EXCELLENT', label: 'Excellent' },
  { value: 'GOOD', label: 'Good' },
  { value: 'FAIR', label: 'Fair / Usable' },
  { value: 'DAMAGED', label: 'Damaged / Needs Repair' },
];
