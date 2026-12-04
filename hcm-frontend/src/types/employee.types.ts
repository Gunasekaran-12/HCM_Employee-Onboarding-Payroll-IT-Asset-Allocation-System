export type Department =
  | 'ENGINEERING'
  | 'PRODUCT'
  | 'HUMAN_RESOURCES'
  | 'FINANCE'
  | 'OPERATIONS'
  | 'SALES'
  | 'MARKETING'
  | 'IT_SUPPORT'
  | string;

export type EmploymentStatus =
  | 'DRAFT'
  | 'PENDING_APPROVAL'
  | 'APPROVED'
  | 'ACTIVE'
  | 'PROBATION'
  | 'NOTICE_PERIOD'
  | 'ON_LEAVE'
  | 'INACTIVE'
  | 'TERMINATED';

export type EmploymentType =
  | 'FULL_TIME'
  | 'PART_TIME'
  | 'CONTRACT'
  | 'INTERN';

export interface Employee {
  id: string;
  userId?: string;
  employeeCode: string;
  firstName: string;
  lastName: string;
  email: string;
  phone: string;
  departmentId?: string;
  department: Department;
  designationId?: string;
  designation: string;
  joiningDate: string;
  employmentType: EmploymentType;
  status: EmploymentStatus;
  reportingManagerId?: string;
  reportingManagerName?: string;
  panNumber?: string;
  aadhaarNumber?: string;
  bankAccountNumber?: string;
  bankIfsc?: string;
  bankName?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface CreateEmployeeInput {
  firstName: string;
  lastName: string;
  email: string;
  phone: string;
  department: Department;
  designation: string;
  joiningDate: string;
  employmentType: EmploymentType;
  status: EmploymentStatus;
  reportingManagerId?: string;
  panNumber?: string;
  aadhaarNumber?: string;
  bankAccountNumber?: string;
  bankIfsc?: string;
  bankName?: string;
}

export interface UpdateEmployeeInput extends Partial<CreateEmployeeInput> {
  id: string;
}

export interface EmployeeFilterParams {
  search?: string;
  department?: Department | 'ALL';
  designation?: string;
  status?: EmploymentStatus | 'ALL';
  page?: number;
  size?: number;
  sort?: string;
  direction?: 'asc' | 'desc';
}

export interface EmployeeDocument {
  id: string;
  employeeId: string;
  documentType: string;
  fileName: string;
  contentType: string;
  fileSize: number;
  verificationStatus: 'PENDING' | 'VERIFIED' | 'REJECTED';
  verifiedBy?: string;
  verifiedAt?: string;
  remarks?: string;
  uploadedAt: string;
}

export interface EmployeeHistoryEntry {
  id: string;
  employeeId: string;
  eventType: string;
  previousValue?: string;
  newValue?: string;
  remarks?: string;
  changedBy: string;
  changedAt: string;
}
