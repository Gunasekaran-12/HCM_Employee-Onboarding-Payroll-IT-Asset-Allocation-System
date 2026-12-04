import React from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Modal } from '@/components/common/Modal';
import { Button } from '@/components/common/Button';
import { SelectField } from '@/components/forms/SelectField';
import { InputField } from '@/components/forms/InputField';
import { TextareaField } from '@/components/forms/TextareaField';
import { Asset } from '@/types/asset.types';
import { useAllocateAsset } from '@/hooks/useAssets';
import { useEmployees } from '@/hooks/useEmployees';

const allocateSchema = z.object({
  employeeId: z.string().min(1, 'Please select an employee'),
  expectedReturnDate: z.string().optional(),
  notes: z.string().optional(),
});

type AllocateFormData = z.infer<typeof allocateSchema>;

export interface AllocateAssetModalProps {
  isOpen: boolean;
  onClose: () => void;
  asset: Asset | null;
}

export const AllocateAssetModal: React.FC<AllocateAssetModalProps> = ({
  isOpen,
  onClose,
  asset,
}) => {
  const allocateMutation = useAllocateAsset();
  const { data: employeesData } = useEmployees({ size: 100 });

  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<AllocateFormData>({
    resolver: zodResolver(allocateSchema),
    defaultValues: {
      employeeId: '',
      expectedReturnDate: '',
      notes: '',
    },
  });

  if (!asset) return null;

  // Verify availability in UI before allowing submission
  const isAvailable = asset.status === 'AVAILABLE';

  const onSubmit = async (data: AllocateFormData) => {
    if (!isAvailable) {
      setError('employeeId', {
        type: 'manual',
        message: 'This asset is currently not available for allocation.',
      });
      return;
    }

    try {
      await allocateMutation.mutateAsync({
        assetId: asset.id,
        employeeId: data.employeeId,
        expectedReturnDate: data.expectedReturnDate,
        notes: data.notes,
      });
      reset();
      onClose();
    } catch (err: unknown) {
      const apiErr = err as { validationErrors?: Array<{ field: string; message: string }> };
      if (apiErr?.validationErrors && Array.isArray(apiErr.validationErrors)) {
        apiErr.validationErrors.forEach((validationErr) => {
          setError(validationErr.field as keyof AllocateFormData, {
            type: 'server',
            message: validationErr.message,
          });
        });
      }
    }
  };

  const employeeOptions = (employeesData?.content || []).map((emp) => ({
    value: emp.id,
    label: `${emp.firstName} ${emp.lastName} (${emp.employeeCode} - ${emp.department})`,
  }));

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title="Allocate IT Equipment"
      description={`Assign ${asset.name} (${asset.assetTag}) to an employee custodian.`}
      size="md"
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        {!isAvailable && (
          <div className="p-3 bg-rose-50 border border-rose-200 rounded-lg text-xs text-rose-800">
            <strong>Warning:</strong> This asset is currently flagged as {asset.status}. It cannot be allocated until returned to available inventory.
          </div>
        )}

        <SelectField
          label="Select Assignee Employee"
          required
          placeholder="-- Choose employee from directory --"
          options={employeeOptions}
          disabled={!isAvailable}
          error={errors.employeeId?.message}
          {...register('employeeId')}
        />

        <InputField
          label="Expected Return Date (Optional)"
          type="date"
          disabled={!isAvailable}
          error={errors.expectedReturnDate?.message}
          {...register('expectedReturnDate')}
        />

        <TextareaField
          label="Allocation Notes / Condition Remarks"
          placeholder="e.g. Dispatched with charger, USB-C adapter, and corporate sleeve..."
          rows={3}
          disabled={!isAvailable}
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
            disabled={!isAvailable}
            isLoading={isSubmitting || allocateMutation.isPending}
          >
            Confirm Allocation
          </Button>
        </div>
      </form>
    </Modal>
  );
};
