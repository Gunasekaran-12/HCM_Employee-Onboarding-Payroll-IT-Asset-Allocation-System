import React from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Modal } from '@/components/common/Modal';
import { Button } from '@/components/common/Button';
import { InputField } from '@/components/forms/InputField';
import { SelectField } from '@/components/forms/SelectField';
import { TextareaField } from '@/components/forms/TextareaField';
import { CreateAssetInput } from '@/types/asset.types';
import { ASSET_TYPES, ASSET_CONDITIONS } from '@/constants';
import { useCreateAsset } from '@/hooks/useAssets';

const assetSchema = z.object({
  assetTag: z.string().min(3, 'Asset tag is required (e.g. AST-2026-001)'),
  serialNumber: z.string().min(3, 'Serial number is required'),
  name: z.string().min(2, 'Asset name is required'),
  type: z.enum(['LAPTOP', 'DESKTOP', 'MONITOR', 'MOBILE_DEVICE', 'PERIPHERAL', 'SOFTWARE_LICENSE']),
  model: z.string().min(2, 'Model is required'),
  specifications: z.string().min(2, 'Specifications are required'),
  condition: z.enum(['NEW', 'EXCELLENT', 'GOOD', 'FAIR', 'DAMAGED']),
  purchaseDate: z.string().min(1, 'Purchase date is required'),
  warrantyExpiry: z.string().min(1, 'Warranty expiry date is required'),
});

type AssetFormData = z.infer<typeof assetSchema>;

export interface RegisterAssetModalProps {
  isOpen: boolean;
  onClose: () => void;
}

export const RegisterAssetModal: React.FC<RegisterAssetModalProps> = ({ isOpen, onClose }) => {
  const createMutation = useCreateAsset();

  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<AssetFormData>({
    resolver: zodResolver(assetSchema),
    defaultValues: {
      assetTag: '',
      serialNumber: '',
      name: '',
      type: 'LAPTOP',
      model: '',
      specifications: '',
      condition: 'NEW',
      purchaseDate: new Date().toISOString().split('T')[0],
      warrantyExpiry: new Date(Date.now() + 365 * 24 * 60 * 60 * 1000).toISOString().split('T')[0],
    },
  });

  const onSubmit = async (data: AssetFormData) => {
    try {
      await createMutation.mutateAsync(data as CreateAssetInput);
      reset();
      onClose();
    } catch (err: unknown) {
      const apiErr = err as { validationErrors?: Array<{ field: string; message: string }> };
      if (apiErr?.validationErrors && Array.isArray(apiErr.validationErrors)) {
        apiErr.validationErrors.forEach((validationErr) => {
          setError(validationErr.field as keyof AssetFormData, {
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
      title="Register IT Hardware / License"
      description="Add a new physical asset or software license to the IT inventory repository."
      size="lg"
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <InputField
            label="Asset Tag / Barcode"
            required
            placeholder="e.g. AST-2026-089"
            error={errors.assetTag?.message}
            {...register('assetTag')}
          />
          <InputField
            label="Hardware Serial Number"
            required
            placeholder="e.g. C02G9012MD6R"
            error={errors.serialNumber?.message}
            {...register('serialNumber')}
          />
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <InputField
            label="Asset Name"
            required
            placeholder="e.g. MacBook Pro 16 M3 Max"
            error={errors.name?.message}
            {...register('name')}
          />
          <SelectField
            label="Asset Type"
            required
            options={ASSET_TYPES}
            error={errors.type?.message}
            {...register('type')}
          />
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <InputField
            label="Manufacturer & Model"
            required
            placeholder="e.g. Apple MacBook Pro A2991"
            error={errors.model?.message}
            {...register('model')}
          />
          <SelectField
            label="Physical Condition"
            required
            options={ASSET_CONDITIONS}
            error={errors.condition?.message}
            {...register('condition')}
          />
        </div>

        <TextareaField
          label="Technical Specifications"
          required
          placeholder="e.g. 36GB Unified Memory, 1TB SSD, Space Black"
          rows={2}
          error={errors.specifications?.message}
          {...register('specifications')}
        />

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <InputField
            label="Purchase Date"
            type="date"
            required
            error={errors.purchaseDate?.message}
            {...register('purchaseDate')}
          />
          <InputField
            label="Warranty Expiration Date"
            type="date"
            required
            error={errors.warrantyExpiry?.message}
            {...register('warrantyExpiry')}
          />
        </div>

        <div className="flex items-center justify-end gap-3 pt-3 border-t border-slate-100">
          <Button variant="outline" onClick={onClose} disabled={isSubmitting}>
            Cancel
          </Button>
          <Button
            type="submit"
            variant="primary"
            isLoading={isSubmitting || createMutation.isPending}
          >
            Register Asset
          </Button>
        </div>
      </form>
    </Modal>
  );
};

