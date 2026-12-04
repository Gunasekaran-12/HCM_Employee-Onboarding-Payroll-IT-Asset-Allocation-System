import React, { useEffect } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Modal } from '@/components/common/Modal';
import { Button } from '@/components/common/Button';
import { InputField } from '@/components/forms/InputField';
import { SelectField } from '@/components/forms/SelectField';
import { Employee, CreateEmployeeInput } from '@/types/employee.types';
import { ApiError } from '@/types/common.types';
import { DEPARTMENTS, EMPLOYMENT_STATUSES, EMPLOYMENT_TYPES } from '@/constants';
import { useCreateEmployee, useUpdateEmployee } from '@/hooks/useEmployees';

const employeeFormSchema = z.object({
  firstName: z.string().min(2, 'First name must be at least 2 characters'),
  lastName: z.string().min(1, 'Last name is required'),
  email: z.string().email('Invalid email address format'),
  phone: z.string().min(10, 'Phone must be at least 10 digits'),
  department: z.enum([
    'ENGINEERING',
    'PRODUCT',
    'HUMAN_RESOURCES',
    'FINANCE',
    'OPERATIONS',
    'SALES',
    'MARKETING',
    'IT_SUPPORT',
  ]),
  designation: z.string().min(2, 'Designation is required'),
  joiningDate: z.string().min(1, 'Joining date is required'),
  employmentType: z.enum(['FULL_TIME', 'PART_TIME', 'CONTRACT', 'INTERN']),
  status: z.enum(['DRAFT', 'PENDING_APPROVAL', 'APPROVED', 'ACTIVE', 'PROBATION', 'NOTICE_PERIOD', 'TERMINATED', 'INACTIVE', 'ON_LEAVE']),
  panNumber: z.string().optional(),
  bankAccountNumber: z.string().optional(),
  bankIfsc: z.string().optional(),
  bankName: z.string().optional(),
});

type EmployeeFormData = z.infer<typeof employeeFormSchema>;

export interface EmployeeFormModalProps {
  isOpen: boolean;
  onClose: () => void;
  employeeToEdit?: Employee | null;
}

export const EmployeeFormModal: React.FC<EmployeeFormModalProps> = ({
  isOpen,
  onClose,
  employeeToEdit,
}) => {
  const isEditing = Boolean(employeeToEdit);
  const createMutation = useCreateEmployee();
  const updateMutation = useUpdateEmployee();

  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<EmployeeFormData>({
    resolver: zodResolver(employeeFormSchema),
    defaultValues: {
      firstName: '',
      lastName: '',
      email: '',
      phone: '',
      department: 'ENGINEERING',
      designation: '',
      joiningDate: new Date().toISOString().split('T')[0],
      employmentType: 'FULL_TIME',
      status: 'PROBATION',
      panNumber: '',
      bankAccountNumber: '',
      bankIfsc: '',
      bankName: '',
    },
  });

  useEffect(() => {
    if (employeeToEdit) {
      const normalizedDept = (employeeToEdit.department || 'ENGINEERING')
        .trim()
        .toUpperCase()
        .replace(/[\s-]+/g, '_');
      const mappedDept =
        normalizedDept === 'IT_INFRASTRUCTURE' || normalizedDept === 'IT'
          ? 'IT_SUPPORT'
          : normalizedDept === 'EXECUTIVE'
          ? 'OPERATIONS'
          : normalizedDept;
      reset({
        firstName: employeeToEdit.firstName,
        lastName: employeeToEdit.lastName,
        email: employeeToEdit.email,
        phone: employeeToEdit.phone,
        department: mappedDept as EmployeeFormData['department'],
        designation: employeeToEdit.designation,
        joiningDate: employeeToEdit.joiningDate?.split('T')[0] || '',
        employmentType: employeeToEdit.employmentType,
        status: employeeToEdit.status,
        panNumber: employeeToEdit.panNumber || '',
        bankAccountNumber: employeeToEdit.bankAccountNumber || '',
        bankIfsc: employeeToEdit.bankIfsc || '',
        bankName: employeeToEdit.bankName || '',
      });
    } else {
      reset({
        firstName: '',
        lastName: '',
        email: '',
        phone: '',
        department: 'ENGINEERING',
        designation: '',
        joiningDate: new Date().toISOString().split('T')[0],
        employmentType: 'FULL_TIME',
        status: 'PROBATION',
        panNumber: '',
        bankAccountNumber: '',
        bankIfsc: '',
        bankName: '',
      });
    }
  }, [employeeToEdit, reset, isOpen]);

  const onSubmit = async (data: EmployeeFormData) => {
    try {
      if (isEditing && employeeToEdit) {
        await updateMutation.mutateAsync({
          id: employeeToEdit.id,
          data,
        });
      } else {
        await createMutation.mutateAsync(data as CreateEmployeeInput);
      }
      onClose();
    } catch (err: unknown) {
      // Map server-side validation errors to React Hook Form fields
      const apiErr = err as Partial<ApiError>;
      if (apiErr?.validationErrors && Array.isArray(apiErr.validationErrors)) {
        apiErr.validationErrors.forEach((validationErr) => {
          setError(validationErr.field as keyof EmployeeFormData, {
            type: 'server',
            message: validationErr.message,
          });
        });
      }
    }
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={isEditing ? 'Edit Employee Profile' : 'Register New Employee'}
      description={
        isEditing
          ? `Update details for employee ${employeeToEdit?.employeeCode}`
          : 'Create a permanent personnel record in the HCM database.'
      }
      size="lg"
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        {/* Personal Details */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <InputField
            label="First Name"
            required
            error={errors.firstName?.message}
            {...register('firstName')}
          />
          <InputField
            label="Last Name"
            required
            error={errors.lastName?.message}
            {...register('lastName')}
          />
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <InputField
            label="Work Email"
            type="email"
            required
            error={errors.email?.message}
            {...register('email')}
          />
          <InputField
            label="Contact Phone"
            required
            error={errors.phone?.message}
            {...register('phone')}
          />
        </div>

        {/* Job Details */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <SelectField
            label="Department"
            required
            options={DEPARTMENTS}
            error={errors.department?.message}
            {...register('department')}
          />
          <InputField
            label="Designation / Job Title"
            required
            placeholder="e.g. Senior Software Engineer"
            error={errors.designation?.message}
            {...register('designation')}
          />
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <InputField
            label="Date of Joining"
            type="date"
            required
            error={errors.joiningDate?.message}
            {...register('joiningDate')}
          />
          <SelectField
            label="Employment Type"
            required
            options={EMPLOYMENT_TYPES}
            error={errors.employmentType?.message}
            {...register('employmentType')}
          />
          <SelectField
            label="Status"
            required
            options={EMPLOYMENT_STATUSES.map((s) => ({ value: s.value, label: s.label }))}
            error={errors.status?.message}
            {...register('status')}
          />
        </div>

        {/* Banking and Tax Information */}
        <div className="pt-2 border-t border-slate-100">
          <h4 className="text-xs font-semibold text-slate-700 uppercase tracking-wider mb-3">
            Financial & Compliance Details
          </h4>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <InputField
              label="PAN Card Number"
              placeholder="ABCDE1234F"
              error={errors.panNumber?.message}
              {...register('panNumber')}
            />
            <InputField
              label="Bank Account Number"
              placeholder="e.g. 50100412345678"
              error={errors.bankAccountNumber?.message}
              {...register('bankAccountNumber')}
            />
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 mt-3">
            <InputField
              label="Bank IFSC Code"
              placeholder="HDFC0001234"
              error={errors.bankIfsc?.message}
              {...register('bankIfsc')}
            />
            <InputField
              label="Bank Name"
              placeholder="e.g. HDFC Bank Ltd"
              error={errors.bankName?.message}
              {...register('bankName')}
            />
          </div>
        </div>

        <div className="flex items-center justify-end gap-3 pt-4 border-t border-slate-100">
          <Button variant="outline" onClick={onClose} disabled={isSubmitting}>
            Cancel
          </Button>
          <Button
            type="submit"
            variant="primary"
            isLoading={isSubmitting || createMutation.isPending || updateMutation.isPending}
          >
            {isEditing ? 'Save Changes' : 'Create Employee Record'}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

