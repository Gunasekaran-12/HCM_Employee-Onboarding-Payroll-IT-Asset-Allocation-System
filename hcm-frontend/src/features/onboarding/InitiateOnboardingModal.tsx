import React from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Modal } from '@/components/common/Modal';
import { Button } from '@/components/common/Button';
import { InputField } from '@/components/forms/InputField';
import { SelectField } from '@/components/forms/SelectField';
import { TextareaField } from '@/components/forms/TextareaField';
import { CreateOnboardingInput } from '@/types/onboarding.types';
import { ApiError } from '@/types/common.types';
import { DEPARTMENTS } from '@/constants';
import { useInitiateOnboarding } from '@/hooks/useOnboarding';

const onboardingSchema = z.object({
  candidateName: z.string().min(2, 'Candidate name is required'),
  email: z.string().email('Please provide a valid email'),
  phone: z.string().min(10, 'Contact number is required'),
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
  designation: z.string().min(2, 'Job title is required'),
  expectedJoiningDate: z.string().min(1, 'Expected joining date is required'),
  notes: z.string().optional(),
});

type OnboardingFormData = z.infer<typeof onboardingSchema>;

export interface InitiateOnboardingModalProps {
  isOpen: boolean;
  onClose: () => void;
}

export const InitiateOnboardingModal: React.FC<InitiateOnboardingModalProps> = ({
  isOpen,
  onClose,
}) => {
  const initiateMutation = useInitiateOnboarding();

  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<OnboardingFormData>({
    resolver: zodResolver(onboardingSchema),
    defaultValues: {
      candidateName: '',
      email: '',
      phone: '',
      department: 'ENGINEERING',
      designation: '',
      expectedJoiningDate: new Date().toISOString().split('T')[0],
      notes: '',
    },
  });

  const onSubmit = async (data: OnboardingFormData) => {
    try {
      await initiateMutation.mutateAsync(data as CreateOnboardingInput);
      reset();
      onClose();
    } catch (err: unknown) {
      const apiErr = err as Partial<ApiError>;
      if (apiErr?.validationErrors && Array.isArray(apiErr.validationErrors)) {
        apiErr.validationErrors.forEach((validationErr) => {
          setError(validationErr.field as keyof OnboardingFormData, {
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
      title="Initiate Candidate Onboarding"
      description="Create a new onboarding workflow and generate provisioning checklists for HR, IT, and Finance."
      size="md"
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <InputField
          label="Candidate Full Name"
          required
          placeholder="e.g. Rahul Sharma"
          error={errors.candidateName?.message}
          {...register('candidateName')}
        />

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <InputField
            label="Personal Email"
            type="email"
            required
            placeholder="candidate@gmail.com"
            error={errors.email?.message}
            {...register('email')}
          />
          <InputField
            label="Contact Phone"
            required
            placeholder="+91 98765 43210"
            error={errors.phone?.message}
            {...register('phone')}
          />
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <SelectField
            label="Assigned Department"
            required
            options={DEPARTMENTS}
            error={errors.department?.message}
            {...register('department')}
          />
          <InputField
            label="Job Designation"
            required
            placeholder="e.g. Lead QA Engineer"
            error={errors.designation?.message}
            {...register('designation')}
          />
        </div>

        <InputField
          label="Expected Joining Date"
          type="date"
          required
          error={errors.expectedJoiningDate?.message}
          {...register('expectedJoiningDate')}
        />

        <TextareaField
          label="Internal Hiring Notes / Equipment Preferences"
          placeholder="Specify required workstation specs or special setup instructions..."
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
            isLoading={isSubmitting || initiateMutation.isPending}
          >
            Start Onboarding Pipeline
          </Button>
        </div>
      </form>
    </Modal>
  );
};

