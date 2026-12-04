export type AssetType =
  | 'LAPTOP'
  | 'DESKTOP'
  | 'MONITOR'
  | 'KEYBOARD'
  | 'MOUSE'
  | 'MOBILE_PHONE'
  | 'HEADSET'
  | 'ID_CARD'
  | 'OTHER'
  | 'MOBILE_DEVICE'
  | 'PERIPHERAL'
  | 'SOFTWARE_LICENSE';

export type AssetStatus =
  | 'AVAILABLE'
  | 'ALLOCATED'
  | 'UNDER_MAINTENANCE'
  | 'IN_MAINTENANCE'
  | 'DAMAGED'
  | 'RETIRED';

export type AssetCondition =
  | 'NEW'
  | 'EXCELLENT'
  | 'GOOD'
  | 'FAIR'
  | 'DAMAGED';

export interface AssetAllocationHistory {
  id: string;
  employeeId: string;
  employeeName: string;
  allocatedDate: string;
  expectedReturnDate?: string;
  returnedDate?: string;
  allocatedBy?: string;
  returnCondition?: AssetCondition;
  status?: string;
  notes?: string;
}

export interface AssetMaintenance {
  id: string;
  assetId: string;
  issueDescription: string;
  vendorName?: string;
  maintenanceCost: number;
  startedAt: string;
  completedAt?: string;
  status: 'IN_PROGRESS' | 'COMPLETED';
  recordedBy: string;
  notes?: string;
}

export interface Asset {
  id: string;
  assetTag: string;
  serialNumber: string;
  name: string;
  type: AssetType;
  categoryName?: string;
  manufacturer?: string;
  model: string;
  specifications: string;
  location?: string;
  condition: AssetCondition;
  status: AssetStatus;
  allocatedEmployeeId?: string;
  allocatedEmployeeName?: string;
  allocatedDate?: string;
  expectedReturnDate?: string;
  purchaseDate: string;
  warrantyExpiry: string;
  purchaseCost?: number;
  history?: AssetAllocationHistory[];
  createdAt: string;
}

export interface CreateAssetInput {
  assetTag: string;
  serialNumber: string;
  name: string;
  type: AssetType;
  manufacturer?: string;
  model: string;
  specifications?: string;
  location?: string;
  condition: AssetCondition;
  purchaseDate: string;
  warrantyExpiry?: string;
  purchaseCost?: number;
}

export interface AllocateAssetInput {
  assetId: string;
  employeeId: string;
  notes?: string;
  expectedReturnDate?: string;
}

export interface ReturnAssetInput {
  assetId: string;
  condition: AssetCondition;
  notes?: string;
  sendToMaintenance?: boolean;
}
