export type PayrollStatus = 'DRAFT' | 'PROCESSING' | 'APPROVED' | 'PAID' | 'REJECTED';

export interface SalaryStructure {
  id: string;
  code: string;
  name: string;
  description?: string;
  departmentId?: string;
  basicPercent: number;
  hraPercent: number;
  allowancePercent: number;
  pfPercent: number;
  professionalTax: number;
  defaultTdsPercent: number;
  active: boolean;
}

export interface EmployeeSalaryHistory {
  id: string;
  employeeId: string;
  salaryStructureId?: string;
  basicSalary: number;
  hra: number;
  specialAllowance: number;
  conveyanceAllowance: number;
  bonus: number;
  grossSalary: number;
  pfDeduction: number;
  ptDeduction: number;
  tdsDeduction: number;
  effectiveFrom: string;
  effectiveTo?: string;
  approvedBy?: string;
  remarks?: string;
  createdAt: string;
}

export interface ConfigureSalaryInput {
  employeeId: string;
  salaryStructureId?: string;
  basicSalary: number;
  hra: number;
  specialAllowance: number;
  conveyanceAllowance?: number;
  bonus?: number;
  pfDeduction?: number;
  ptDeduction?: number;
  tdsDeduction?: number;
  effectiveFrom?: string;
  remarks?: string;
}

export interface PayrollRecord {
  id: string;
  payrollRunId: string;
  employeeId: string;
  employeeName: string;
  employeeCode: string;
  department: string;
  designation: string;
  bankAccountMasked: string;
  period: string;
  basicSalary: number;
  hra: number;
  specialAllowance: number;
  conveyanceAllowance: number;
  bonus?: number;
  grossSalary: number;
  providentFund: number;
  professionalTax: number;
  incomeTaxTds: number;
  otherDeductions?: number;
  totalDeductions: number;
  netSalary: number;
  paymentStatus: 'PENDING' | 'PROCESSED' | 'PAID' | 'FAILED';
  paidOn?: string;
}

export interface PayrollRun {
  id: string;
  period: string;
  totalEmployees: number;
  totalGrossPay: number;
  totalDeductions: number;
  totalNetPay: number;
  status: PayrollStatus;
  notes?: string;
  initiatedBy: string;
  approvedBy?: string;
  processedAt?: string;
  approvedAt?: string;
  createdAt: string;
}

export interface CreatePayrollRunInput {
  period: string;
  notes?: string;
}
