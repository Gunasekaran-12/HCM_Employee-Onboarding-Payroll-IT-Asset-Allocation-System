import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { UserPlus, Lock, Unlock, Shield, History, UserCheck, UserX } from 'lucide-react';
import { adminUsersApi } from '@/services/api/auth.api';
import { Role, User, LoginHistoryEntry } from '@/types/auth.types';
import { ApiError } from '@/types/common.types';
import { ROLES } from '@/constants';
import { Button } from '@/components/common/Button';
import { Badge } from '@/components/common/Badge';
import { Modal } from '@/components/common/Modal';
import { InputField } from '@/components/forms/InputField';
import { SelectField } from '@/components/forms/SelectField';
import { DataTable, Column } from '@/components/tables/DataTable';
import { SearchInput } from '@/components/forms/SearchInput';
import { formatDate } from '@/utils/formatters';
import { toast } from 'sonner';

const ALL_ROLES = Object.keys(ROLES) as Role[];

export const AdminUsersPage: React.FC = () => {
  const queryClient = useQueryClient();
  const [activeTab, setActiveTab] = useState<'users' | 'logins'>('users');
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [isCreateOpen, setIsCreateOpen] = useState(false);

  const [newUser, setNewUser] = useState({
    email: '',
    password: '',
    firstName: '',
    lastName: '',
    phone: '',
    role: 'HR_ADMIN' as Role,
  });

  const { data: usersData, isLoading: isUsersLoading, error: usersError, refetch: refetchUsers } = useQuery({
    queryKey: ['admin-users', search, page],
    queryFn: () => adminUsersApi.listUsers({ search: search.trim() || undefined, page, size: 10 }),
  });

  const { data: loginHistoryData, isLoading: isLoginsLoading, error: loginsError, refetch: refetchLogins } = useQuery({
    queryKey: ['admin-login-history', page],
    queryFn: () => adminUsersApi.getLoginHistory({ page, size: 15 }),
    enabled: activeTab === 'logins',
  });

  const createMutation = useMutation({
    mutationFn: () =>
      adminUsersApi.createUser({
        email: newUser.email.trim(),
        password: newUser.password,
        firstName: newUser.firstName.trim(),
        lastName: newUser.lastName.trim(),
        phone: newUser.phone.trim() || undefined,
        roles: [newUser.role],
      }),
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['admin-users'] });
      toast.success(`User ${created.email} provisioned with role ${newUser.role}`);
      setIsCreateOpen(false);
      setNewUser({ email: '', password: '', firstName: '', lastName: '', phone: '', role: 'HR_ADMIN' });
    },
    onError: (err: ApiError) => toast.error(err.message || 'Failed to provision user'),
  });

  const statusMutation = useMutation({
    mutationFn: ({ id, active, unlock }: { id: string; active?: boolean; unlock?: boolean }) =>
      adminUsersApi.updateStatus(id, { active, unlock }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin-users'] });
      toast.success('Account security status updated');
    },
    onError: (err: ApiError) => toast.error(err.message || 'Failed to update account status'),
  });

  const userColumns: Column<User>[] = [
    {
      key: 'user',
      header: 'User Account',
      render: (u) => (
        <div className="flex flex-col">
          <span className="font-semibold text-slate-900">
            {u.firstName} {u.lastName}
          </span>
          <span className="text-xs text-slate-500">{u.email}</span>
        </div>
      ),
    },
    {
      key: 'role',
      header: 'Assigned Roles',
      render: (u) => (
        <div className="flex flex-wrap gap-1">
          {(u.roles && u.roles.length > 0 ? u.roles : [u.role]).map((r) => (
            <Badge key={r} variant="brand">
              {r}
            </Badge>
          ))}
        </div>
      ),
    },
    {
      key: 'status',
      header: 'Security State',
      render: (u) => (
        <div className="flex items-center gap-1.5">
          <Badge variant={u.active !== false ? 'success' : 'danger'}>
            {u.active !== false ? 'Active' : 'Disabled'}
          </Badge>
          {u.accountLocked && (
            <Badge variant="warning">
              <Lock className="w-3 h-3 mr-1" />
              Locked
            </Badge>
          )}
        </div>
      ),
    },
    {
      key: 'lastLoginAt',
      header: 'Last Sign In',
      render: (u) => (
        <span className="text-xs text-slate-500">
          {u.lastLoginAt ? formatDate(u.lastLoginAt, 'dd MMM yyyy, HH:mm') : 'Never'}
        </span>
      ),
    },
    {
      key: 'actions',
      header: 'Controls',
      align: 'right',
      render: (u) => (
        <div className="flex items-center justify-end gap-2">
          {u.accountLocked && (
            <Button
              variant="outline"
              size="sm"
              onClick={() => statusMutation.mutate({ id: u.id, unlock: true })}
              leftIcon={<Unlock className="w-3.5 h-3.5" />}
            >
              Unlock
            </Button>
          )}
          <Button
            variant="outline"
            size="sm"
            onClick={() => statusMutation.mutate({ id: u.id, active: u.active === false })}
            leftIcon={u.active === false ? <UserCheck className="w-3.5 h-3.5" /> : <UserX className="w-3.5 h-3.5" />}
          >
            {u.active === false ? 'Activate' : 'Deactivate'}
          </Button>
        </div>
      ),
    },
  ];

  const loginColumns: Column<LoginHistoryEntry>[] = [
    {
      key: 'attemptedAt',
      header: 'Timestamp',
      render: (h) => <span className="font-mono text-xs text-slate-600">{formatDate(h.attemptedAt, 'dd MMM yyyy, HH:mm:ss')}</span>,
    },
    {
      key: 'email',
      header: 'Email',
      render: (h) => <span className="font-medium text-slate-900">{h.email}</span>,
    },
    {
      key: 'success',
      header: 'Outcome',
      render: (h) => (
        <Badge variant={h.success ? 'success' : 'danger'}>
          {h.success ? 'SUCCESS' : 'FAILED'}
        </Badge>
      ),
    },
    {
      key: 'reason',
      header: 'Notes',
      render: (h) => <span className="text-xs text-slate-500">{h.failureReason || 'Authenticated'}</span>,
    },
    {
      key: 'ipAddress',
      header: 'IP Address',
      render: (h) => <span className="font-mono text-xs text-slate-500">{h.ipAddress || '—'}</span>,
    },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 pb-2 border-b border-slate-200">
        <div>
          <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
            Users, Roles & Access Governance
          </h1>
          <p className="text-xs sm:text-sm text-slate-500 mt-1">
            Provision enterprise users, assign least-privilege RBAC roles, and inspect login audit history.
          </p>
        </div>
        <Button variant="primary" leftIcon={<UserPlus className="w-4 h-4" />} onClick={() => setIsCreateOpen(true)}>
          Provision User
        </Button>
      </div>

      <div className="border-b border-slate-200 flex gap-6">
        <button
          type="button"
          onClick={() => { setActiveTab('users'); setPage(0); }}
          className={`pb-3 text-sm font-semibold border-b-2 flex items-center gap-2 ${
            activeTab === 'users' ? 'border-brand-600 text-brand-700' : 'border-transparent text-slate-500 hover:text-slate-800'
          }`}
        >
          <Shield className="w-4 h-4" />
          User Accounts
        </button>
        <button
          type="button"
          onClick={() => { setActiveTab('logins'); setPage(0); }}
          className={`pb-3 text-sm font-semibold border-b-2 flex items-center gap-2 ${
            activeTab === 'logins' ? 'border-brand-600 text-brand-700' : 'border-transparent text-slate-500 hover:text-slate-800'
          }`}
        >
          <History className="w-4 h-4" />
          Login Attempt History
        </button>
      </div>

      {activeTab === 'users' ? (
        <div className="space-y-4">
          <div className="max-w-sm">
            <SearchInput value={search} onChange={(v) => { setSearch(v); setPage(0); }} placeholder="Search by email or name..." />
          </div>
          <DataTable
            columns={userColumns}
            data={usersData?.content || []}
            keyExtractor={(u) => u.id}
            isLoading={isUsersLoading}
            error={usersError}
            onRetry={refetchUsers}
            pagination={usersData ? {
              currentPage: usersData.number,
              pageSize: usersData.size,
              totalElements: usersData.totalElements,
              totalPages: usersData.totalPages,
              onPageChange: setPage,
            } : undefined}
          />
        </div>
      ) : (
        <DataTable
          columns={loginColumns}
          data={loginHistoryData?.content || []}
          keyExtractor={(h) => h.id}
          isLoading={isLoginsLoading}
          error={loginsError}
          onRetry={refetchLogins}
          pagination={loginHistoryData ? {
            currentPage: loginHistoryData.number,
            pageSize: loginHistoryData.size,
            totalElements: loginHistoryData.totalElements,
            totalPages: loginHistoryData.totalPages,
            onPageChange: setPage,
          } : undefined}
        />
      )}

      <Modal isOpen={isCreateOpen} onClose={() => setIsCreateOpen(false)} title="Provision Enterprise User">
        <form
          onSubmit={(e) => {
            e.preventDefault();
            createMutation.mutate();
          }}
          className="space-y-4 text-left"
        >
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <InputField
              label="First Name"
              required
              value={newUser.firstName}
              onChange={(e) => setNewUser((p) => ({ ...p, firstName: e.target.value }))}
            />
            <InputField
              label="Last Name"
              required
              value={newUser.lastName}
              onChange={(e) => setNewUser((p) => ({ ...p, lastName: e.target.value }))}
            />
          </div>
          <InputField
            label="Work Email"
            type="email"
            required
            value={newUser.email}
            onChange={(e) => setNewUser((p) => ({ ...p, email: e.target.value }))}
          />
          <InputField
            label="Initial Password"
            type="password"
            required
            placeholder="Minimum 8 characters"
            value={newUser.password}
            onChange={(e) => setNewUser((p) => ({ ...p, password: e.target.value }))}
          />
          <SelectField
            label="Primary RBAC Role"
            required
            value={newUser.role}
            onChange={(e) => setNewUser((p) => ({ ...p, role: e.target.value as Role }))}
            options={ALL_ROLES.map((r) => ({ value: r, label: `${ROLES[r].name} (${r})` }))}
          />
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={() => setIsCreateOpen(false)}>Cancel</Button>
            <Button type="submit" variant="primary" isLoading={createMutation.isPending}>Create User</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
};
