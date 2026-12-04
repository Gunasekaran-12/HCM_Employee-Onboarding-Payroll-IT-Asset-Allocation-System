import React from 'react';
import { NavLink } from 'react-router-dom';
import {
  LayoutDashboard,
  Users,
  UserPlus,
  CreditCard,
  Laptop,
  CheckSquare,
  FileBarChart,
  User,
  Shield,
  UserCog,
  Settings,
  ChevronLeft,
  ChevronRight,
  Activity,
  Calculator,
  Sparkles,
  TrendingDown,
} from 'lucide-react';
import { useAuth } from '@/features/auth/AuthContext';
import { Role } from '@/types/auth.types';
import {
  APP_NAME,
  HR_ROLES,
  FINANCE_ROLES,
  IT_ROLES,
  MANAGEMENT_ROLES,
} from '@/constants';
import { cn } from '@/utils/cn';

interface NavItem {
  label: string;
  path: string;
  icon: React.ReactNode;
  allowedRoles?: Role[];
}

const NAV_ITEMS: NavItem[] = [
  {
    label: 'Dashboard',
    path: '/dashboard',
    icon: <LayoutDashboard className="w-5 h-5" />,
  },
  {
    label: 'Employees',
    path: '/employees',
    icon: <Users className="w-5 h-5" />,
    allowedRoles: [...HR_ROLES, ...FINANCE_ROLES, 'IT_ADMIN'],
  },
  {
    label: 'Onboarding',
    path: '/onboarding',
    icon: <UserPlus className="w-5 h-5" />,
    allowedRoles: [...HR_ROLES, ...IT_ROLES, ...FINANCE_ROLES],
  },
  {
    label: 'Control Tower',
    path: '/lifecycle-control-tower',
    icon: <Activity className="w-5 h-5" />,
    allowedRoles: [...HR_ROLES, ...IT_ROLES, ...FINANCE_ROLES],
  },
  {
    label: 'Payroll',
    path: '/payroll',
    icon: <CreditCard className="w-5 h-5" />,
    allowedRoles: [...FINANCE_ROLES, 'EMPLOYEE'],
  },
  {
    label: 'Payroll Insights',
    path: '/payroll-intelligence',
    icon: <Calculator className="w-5 h-5" />,
    allowedRoles: [...FINANCE_ROLES, 'HR_ADMIN'],
  },
  {
    label: 'IT Assets',
    path: '/assets',
    icon: <Laptop className="w-5 h-5" />,
    allowedRoles: [...IT_ROLES, 'EMPLOYEE'],
  },
  {
    label: 'Asset Health',
    path: '/asset-intelligence',
    icon: <TrendingDown className="w-5 h-5" />,
    allowedRoles: [...IT_ROLES, 'FINANCE_ADMIN', 'HR_ADMIN'],
  },
  {
    label: 'Skills & Mobility',
    path: '/workforce-intelligence',
    icon: <Sparkles className="w-5 h-5" />,
  },
  {
    label: 'Approvals',
    path: '/approvals',
    icon: <CheckSquare className="w-5 h-5" />,
    allowedRoles: MANAGEMENT_ROLES,
  },
  {
    label: 'Reports',
    path: '/reports',
    icon: <FileBarChart className="w-5 h-5" />,
    allowedRoles: MANAGEMENT_ROLES,
  },
  {
    label: 'Compliance',
    path: '/compliance',
    icon: <Shield className="w-5 h-5" />,
    allowedRoles: ['SUPER_ADMIN', 'HR_ADMIN', 'FINANCE_ADMIN', 'IT_ADMIN'],
  },
  {
    label: 'Users & Roles',
    path: '/admin/users',
    icon: <UserCog className="w-5 h-5" />,
    allowedRoles: ['SUPER_ADMIN'],
  },
  {
    label: 'My Profile',
    path: '/profile',
    icon: <User className="w-5 h-5" />,
  },
  {
    label: 'Settings',
    path: '/settings',
    icon: <Settings className="w-5 h-5" />,
  },
];

export interface SidebarProps {
  isCollapsed: boolean;
  onToggleCollapse: () => void;
  isMobileOpen: boolean;
  onCloseMobile: () => void;
}

export const Sidebar: React.FC<SidebarProps> = ({
  isCollapsed,
  onToggleCollapse,
  isMobileOpen,
  onCloseMobile,
}) => {
  const { user, hasAnyRole } = useAuth();

  const filteredNavItems = NAV_ITEMS.filter((item) => {
    if (!item.allowedRoles) return true;
    if (!user) return false;
    return hasAnyRole(item.allowedRoles);
  });

  const sidebarContent = (
    <div className="flex flex-col h-full bg-navy-950 text-slate-300 border-r border-navy-900 select-none">
      <div className="flex items-center justify-between h-16 px-4 border-b border-navy-900 shrink-0">
        <div className={cn('flex items-center gap-3 overflow-hidden', isCollapsed && 'justify-center w-full')}>
          <div className="flex items-center justify-center w-9 h-9 rounded-lg bg-brand-600 text-white shrink-0 shadow-xs">
            <Shield className="w-5 h-5" />
          </div>
          {!isCollapsed && (
            <div className="flex flex-col truncate">
              <span className="text-sm font-bold text-white tracking-tight truncate">
                {APP_NAME}
              </span>
              <span className="text-[10px] font-medium text-slate-400 uppercase tracking-wider truncate">
                Enterprise Suite
              </span>
            </div>
          )}
        </div>
      </div>

      <nav className="flex-1 overflow-y-auto py-4 px-3 space-y-1">
        {filteredNavItems.map((item) => (
          <NavLink
            key={item.path}
            to={item.path}
            onClick={onCloseMobile}
            className={({ isActive }) =>
              cn(
                'flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium transition-colors group',
                isActive
                  ? 'bg-brand-600 text-white shadow-xs'
                  : 'text-slate-400 hover:text-white hover:bg-navy-900/70',
                isCollapsed && 'justify-center px-2'
              )
            }
            title={isCollapsed ? item.label : undefined}
          >
            <span className="shrink-0">{item.icon}</span>
            {!isCollapsed && <span className="truncate">{item.label}</span>}
          </NavLink>
        ))}
      </nav>

      <div className="hidden lg:flex items-center justify-end p-3 border-t border-navy-900">
        <button
          type="button"
          onClick={onToggleCollapse}
          className="p-2 rounded-lg text-slate-400 hover:text-white hover:bg-navy-900 transition-colors"
          aria-label={isCollapsed ? 'Expand sidebar' : 'Collapse sidebar'}
        >
          {isCollapsed ? (
            <ChevronRight className="w-4 h-4" />
          ) : (
            <ChevronLeft className="w-4 h-4" />
          )}
        </button>
      </div>
    </div>
  );

  return (
    <>
      {isMobileOpen && (
        <div
          className="fixed inset-0 z-40 bg-slate-950/60 backdrop-blur-xs lg:hidden"
          onClick={onCloseMobile}
          aria-hidden="true"
        />
      )}

      <aside
        className={cn(
          'fixed inset-y-0 left-0 z-50 w-64 transform transition-transform duration-200 ease-in-out lg:hidden',
          isMobileOpen ? 'translate-x-0' : '-translate-x-full'
        )}
      >
        {sidebarContent}
      </aside>

      <aside
        className={cn(
          'hidden lg:block shrink-0 transition-all duration-200 ease-in-out',
          isCollapsed ? 'w-20' : 'w-64'
        )}
      >
        {sidebarContent}
      </aside>
    </>
  );
};
