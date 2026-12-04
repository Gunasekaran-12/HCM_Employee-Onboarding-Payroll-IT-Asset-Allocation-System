import React from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Modal } from '@/components/common/Modal';
import { Button } from '@/components/common/Button';
import { InputField } from '@/components/forms/InputField';
import { TextareaField } from '@/components/forms/TextareaField';
import { useCreatePayrollRun } from '@/hooks/usePayroll';

const payrollRunSchema = z.object({
  period: z
    .string()
    .regex(/^\d{4}-(0[1-9]|1[0-2])$/, 'Period must be in YYYY-MM format (e.g. 2026-10)'),
  notes: z.string().optional(),
});

type PayrollRunFormData = z.infer<typeof payrollRunSchema>;

export interface CreatePayrollRunModalProps {
  isOpen: boolean;
  onClose: () => void;
}

export const CreatePayrollRunModal: React.FC<CreatePayrollRunModalProps> = ({ isOpen, onClose }) => {
  const createRunMutation = useCreatePayrollRun();

  const currentMonthPeriod = new Date().toISOString().slice(0, 7);

  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<PayrollRunFormData>({
    resolver: zodResolver(payrollRunSchema),
    defaultValues: {
      period: currentMonthPeriod,
      notes: '',
    },
  });

  const onSubmit = async (data: PayrollRunFormData) => {
    try {
      await createRunMutation.mutateAsync(data);
      reset();
      onClose();
    } catch (err: unknown) {
      const apiErr = err as { validationErrors?: Array<{ field: string; message: string }> };
      if (apiErr?.validationErrors && Array.isArray(apiErr.validationErrors)) {
        apiErr.validationErrors.forEach((validationErr) => {
          setError(validationErr.field as keyof PayrollRunFormData, {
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
      title="Initialize Payroll Processing Cycle"
      description="Create a draft payroll run for an upcoming monthly cycle. Calculations will be computed by the backend."
      size="sm"
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <InputField
          label="Payroll Period (YYYY-MM)"
          placeholder="2026-10"
          required
          helperText="Select the target compensation month and year."
          error={errors.period?.message}
          {...register('period')}
        />

        <TextareaField
          label="Notes / Adjustment Remarks"
          placeholder="e.g. Annual bonus inclusion or festive advance adjustments..."
          rows={3}
          error={errors.notes?.message}
          {...register('notes')}
        />

        <div className="flex items-center justify-end gap-3 pt-3 border-t border-slate-100">
          <Button variant="outline" onClick={onClose} disabled={isSubmitting}>
            Cancel
          </Button>
          <Button
            type="submit"
            variant="primary"
            isLoading={isSubmitting || createRunMutation.isPending}
          >
            Create Draft Run
          </Button>
        </div>
      </form>
    </Modal>
  );
};

