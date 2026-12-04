import React from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Modal } from '@/components/common/Modal';
import { Button } from '@/components/common/Button';
import { SelectField } from '@/components/forms/SelectField';
import { TextareaField } from '@/components/forms/TextareaField';
import { Asset, AssetCondition } from '@/types/asset.types';
import { ASSET_CONDITIONS } from '@/constants';
import { useReturnAsset } from '@/hooks/useAssets';

const returnSchema = z.object({
  condition: z.enum(['NEW', 'EXCELLENT', 'GOOD', 'FAIR', 'DAMAGED']),
  notes: z.string().optional(),
});

type ReturnFormData = z.infer<typeof returnSchema>;

export interface ReturnAssetModalProps {
  isOpen: boolean;
  onClose: () => void;
  asset: Asset | null;
}

export const ReturnAssetModal: React.FC<ReturnAssetModalProps> = ({
  isOpen,
  onClose,
  asset,
}) => {
  const returnMutation = useReturnAsset();

  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<ReturnFormData>({
    resolver: zodResolver(returnSchema),
    defaultValues: {
      condition: asset?.condition || 'GOOD',
      notes: '',
    },
  });

  if (!asset) return null;

  const onSubmit = async (data: ReturnFormData) => {
    try {
      await returnMutation.mutateAsync({
        assetId: asset.id,
        condition: data.condition as AssetCondition,
        notes: data.notes,
      });
      reset();
      onClose();
    } catch (err: unknown) {
      const apiErr = err as { validationErrors?: Array<{ field: string; message: string }> };
      if (apiErr?.validationErrors && Array.isArray(apiErr.validationErrors)) {
        apiErr.validationErrors.forEach((validationErr) => {
          setError(validationErr.field as keyof ReturnFormData, {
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
      title="Process Asset Return"
      description={`Record return of ${asset.name} (${asset.assetTag}) from custodian ${asset.allocatedEmployeeName || 'employee'}.`}
      size="sm"
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <SelectField
          label="Inspected Physical Condition"
          required
          options={ASSET_CONDITIONS}
          error={errors.condition?.message}
          {...register('condition')}
        />

        <TextareaField
          label="Inspection Notes / Defect Details"
          placeholder="Note any physical wear, missing accessories, or software wipe status..."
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
            isLoading={isSubmitting || returnMutation.isPending}
          >
            Confirm Return to Inventory
          </Button>
        </div>
      </form>
    </Modal>
  );
};

