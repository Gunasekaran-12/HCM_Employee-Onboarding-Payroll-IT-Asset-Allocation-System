import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Plus, UserPlus, RotateCcw, Filter, Eye } from 'lucide-react';
import { useAuth } from '@/features/auth/AuthContext';
import { useAssets } from '@/hooks/useAssets';
import { Asset, AssetType, AssetStatus } from '@/types/asset.types';
import { IT_ROLES, ASSET_TYPES } from '@/constants';
import { Button } from '@/components/common/Button';
import { Badge } from '@/components/common/Badge';
import { SearchInput } from '@/components/forms/SearchInput';
import { DataTable, Column } from '@/components/tables/DataTable';
import { RegisterAssetModal } from '@/features/assets/RegisterAssetModal';
import { AllocateAssetModal } from '@/features/assets/AllocateAssetModal';
import { ReturnAssetModal } from '@/features/assets/ReturnAssetModal';
import { formatDate, formatEnum } from '@/utils/formatters';

export const AssetsListPage: React.FC = () => {
  const navigate = useNavigate();
  const { hasAnyRole } = useAuth();
  const isItOrAdmin = hasAnyRole(IT_ROLES);

  // Filters & Pagination
  const [search, setSearch] = useState('');
  const [typeFilter, setTypeFilter] = useState<AssetType | 'ALL'>('ALL');
  const [statusFilter, setStatusFilter] = useState<AssetStatus | 'ALL'>('ALL');
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);

  // Modals state
  const [isRegisterModalOpen, setIsRegisterModalOpen] = useState(false);
  const [assetToAllocate, setAssetToAllocate] = useState<Asset | null>(null);
  const [assetToReturn, setAssetToReturn] = useState<Asset | null>(null);

  const { data: pageData, isLoading, error, refetch } = useAssets({
    search: search.trim() ? search.trim() : undefined,
    type: typeFilter === 'ALL' ? undefined : typeFilter,
    status: statusFilter === 'ALL' ? undefined : statusFilter,
    page,
    size,
  });

  const getStatusBadge = (status: AssetStatus) => {
    switch (status) {
      case 'AVAILABLE':
        return <Badge variant="success">Available</Badge>;
      case 'ALLOCATED':
        return <Badge variant="brand">Allocated</Badge>;
      case 'UNDER_MAINTENANCE':
      case 'IN_MAINTENANCE':
        return <Badge variant="warning">Under Maintenance</Badge>;
      case 'DAMAGED':
        return <Badge variant="danger">Damaged</Badge>;
      case 'RETIRED':
      default:
        return <Badge variant="danger">Retired</Badge>;
    }
  };

  const columns: Column<Asset>[] = [
    {
      key: 'assetTag',
      header: 'Asset Tag & Barcode',
      render: (asset) => (
        <div className="flex flex-col">
          <span className="font-mono font-bold text-slate-900 text-xs">{asset.assetTag}</span>
          <span className="font-mono text-[11px] text-slate-400">SN: {asset.serialNumber}</span>
        </div>
      ),
    },
    {
      key: 'name',
      header: 'Device & Model',
      render: (asset) => (
        <div className="flex flex-col">
          <span className="font-semibold text-slate-900">{asset.name}</span>
          <span className="text-xs text-slate-500">{asset.model}</span>
        </div>
      ),
    },
    {
      key: 'type',
      header: 'Category',
      render: (asset) => (
        <span className="text-xs font-medium text-slate-700">{formatEnum(asset.type)}</span>
      ),
    },
    {
      key: 'status',
      header: 'Availability',
      render: (asset) => getStatusBadge(asset.status),
    },
    {
      key: 'custodian',
      header: 'Current Assignee',
      render: (asset) => (
        <div className="flex flex-col">
          <span className="text-xs font-semibold text-slate-800">
            {asset.allocatedEmployeeName || '— Unassigned —'}
          </span>
          {asset.allocatedDate && (
            <span className="text-[11px] text-slate-400">
              Assigned {formatDate(asset.allocatedDate)}
            </span>
          )}
        </div>
      ),
    },
    {
      key: 'condition',
      header: 'Condition',
      render: (asset) => (
        <span className="text-xs font-medium text-slate-600">{formatEnum(asset.condition)}</span>
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'right',
      render: (asset) => (
        <div className="flex items-center justify-end gap-2" onClick={(e) => e.stopPropagation()}>
          <Button
            variant="ghost"
            size="sm"
            onClick={() => navigate(`/assets/${asset.id}`)}
            leftIcon={<Eye className="w-3.5 h-3.5" />}
          >
            Details
          </Button>

          {isItOrAdmin && asset.status === 'AVAILABLE' && (
            <Button
              variant="outline"
              size="sm"
              onClick={() => setAssetToAllocate(asset)}
              leftIcon={<UserPlus className="w-3.5 h-3.5" />}
            >
              Allocate
            </Button>
          )}

          {isItOrAdmin && asset.status === 'ALLOCATED' && (
            <Button
              variant="outline"
              size="sm"
              onClick={() => setAssetToReturn(asset)}
              leftIcon={<RotateCcw className="w-3.5 h-3.5" />}
            >
              Return
            </Button>
          )}
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      {/* Header and Add Action */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 pb-2 border-b border-slate-200">
        <div>
          <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
            IT Asset Allocation & Inventory
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Enterprise hardware custody tracking, provisioning lifecycle, and maintenance status.
          </p>
        </div>
        {isItOrAdmin && (
          <Button
            variant="primary"
            onClick={() => setIsRegisterModalOpen(true)}
            leftIcon={<Plus className="w-4 h-4" />}
          >
            Register IT Asset
          </Button>
        )}
      </div>

      {/* Filter and Search Bar */}
      <div className="bg-white p-4 rounded-xl border border-slate-200 shadow-xs flex flex-col md:flex-row items-center justify-between gap-4">
        <div className="w-full md:w-80">
          <SearchInput
            value={search}
            onChange={(val) => {
              setSearch(val);
              setPage(0);
            }}
            placeholder="Search by tag, name, or serial number..."
          />
        </div>

        <div className="flex flex-wrap items-center gap-3 w-full md:w-auto">
          <div className="flex items-center gap-1.5 text-xs text-slate-500">
            <Filter className="w-3.5 h-3.5" />
            <span>Filters:</span>
          </div>

          <select
            value={typeFilter}
            onChange={(e) => {
              setTypeFilter(e.target.value as AssetType | 'ALL');
              setPage(0);
            }}
            className="text-xs bg-slate-50 border border-slate-200 rounded-lg px-2.5 py-1.5 text-slate-700 focus:outline-none focus:ring-1 focus:ring-navy-800"
          >
            <option value="ALL">All Categories</option>
            {ASSET_TYPES.map((t) => (
              <option key={t.value} value={t.value}>
                {t.label}
              </option>
            ))}
          </select>

          <select
            value={statusFilter}
            onChange={(e) => {
              setStatusFilter(e.target.value as AssetStatus | 'ALL');
              setPage(0);
            }}
            className="text-xs bg-slate-50 border border-slate-200 rounded-lg px-2.5 py-1.5 text-slate-700 focus:outline-none focus:ring-1 focus:ring-navy-800"
          >
            <option value="ALL">All Statuses</option>
            <option value="AVAILABLE">Available</option>
            <option value="ALLOCATED">Allocated</option>
            <option value="IN_MAINTENANCE">In Maintenance</option>
            <option value="RETIRED">Retired</option>
          </select>
        </div>
      </div>

      {/* Assets Data Table */}
      <DataTable<Asset>
        columns={columns}
        data={pageData?.content || []}
        isLoading={isLoading}
        error={error}
        onRetry={() => refetch()}
        emptyTitle="No IT assets located"
        emptyDescription="No equipment matches your search criteria. Click 'Register IT Asset' to log new hardware."
        onRowClick={(asset) => navigate(`/assets/${asset.id}`)}
        keyExtractor={(asset) => asset.id}
        pagination={{
          currentPage: pageData?.number ?? page,
          totalPages: pageData?.totalPages ?? 1,
          totalElements: pageData?.totalElements ?? 0,
          pageSize: size,
          onPageChange: (newPage) => setPage(newPage),
          onPageSizeChange: (newSize) => {
            setSize(newSize);
            setPage(0);
          },
        }}
      />

      {/* Modals */}
      <RegisterAssetModal
        isOpen={isRegisterModalOpen}
        onClose={() => setIsRegisterModalOpen(false)}
      />

      <AllocateAssetModal
        isOpen={Boolean(assetToAllocate)}
        onClose={() => setAssetToAllocate(null)}
        asset={assetToAllocate}
      />

      <ReturnAssetModal
        isOpen={Boolean(assetToReturn)}
        onClose={() => setAssetToReturn(null)}
        asset={assetToReturn}
      />
    </div>
  );
};
