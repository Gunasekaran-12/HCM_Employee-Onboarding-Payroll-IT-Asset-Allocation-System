import { render, screen } from '@testing-library/react';
import { describe, it, expect, vi } from 'vitest';
import { PayslipModal } from '@/features/payroll/PayslipModal';
import { PayrollRecord } from '@/types/payroll.types';

const mockRecord: PayrollRecord = {
  id: 'pay-123',
  payrollRunId: 'run-1',
  employeeId: 'emp-1',
  employeeName: 'Rahul Sharma',
  employeeCode: 'EMP-00101',
  department: 'Engineering',
  designation: 'Senior Developer',
  bankAccountMasked: '•••• 4321',
  period: '2026-10',
  basicSalary: 80000,
  hra: 32000,
  specialAllowance: 15000,
  conveyanceAllowance: 3000,
  grossSalary: 130000,
  providentFund: 9600,
  professionalTax: 200,
  incomeTaxTds: 15000,
  totalDeductions: 24800,
  netSalary: 105200,
  paymentStatus: 'PROCESSED',
};

describe('PayslipModal component', () => {
  it('renders payslip salary details and INR formatted amounts correctly', () => {
    render(
      <PayslipModal
        isOpen={true}
        onClose={vi.fn()}
        record={mockRecord}
      />
    );

    expect(screen.getByText('Salary Payslip Statement')).toBeInTheDocument();
    expect(screen.getByText('Rahul Sharma')).toBeInTheDocument();
    expect(screen.getByText('EMP-00101')).toBeInTheDocument();
    expect(screen.getByText('October 2026')).toBeInTheDocument();

    // Earnings
    expect(screen.getByText('Basic Salary')).toBeInTheDocument();
    expect(screen.getByText(/80,000\.00/)).toBeInTheDocument();

    // Deductions
    expect(screen.getByText('Provident Fund (PF)')).toBeInTheDocument();
    expect(screen.getByText(/9,600\.00/)).toBeInTheDocument();

    // Net Take-Home Pay
    expect(screen.getByText(/1,05,200\.00/)).toBeInTheDocument();
  });

  it('renders nothing when closed', () => {
    const { container } = render(
      <PayslipModal
        isOpen={false}
        onClose={vi.fn()}
        record={mockRecord}
      />
    );
    expect(container.firstChild).toBeNull();
  });
});
