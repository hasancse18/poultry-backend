import React from 'react';
import { useAuth } from '../../auth/hooks/useAuth';
import { ROLES } from '../../../constants/roles';
import { Card, CardHeader, CardTitle, CardContent } from '../../../components/common/Card';
import { Link } from 'react-router-dom';
import {
  FileText,
  Layers,
  TrendingUp,
  Users,
  Building2,
  Boxes,
  Package,
  Sparkles,
} from 'lucide-react';

export function QuickActions() {
  const { hasAnyRole } = useAuth();

  const actions = [
    {
      title: 'Create Voucher',
      desc: 'Feed / medicine distribution',
      icon: FileText,
      path: '/vouchers',
      color: 'bg-brand-50 text-brand-700 hover:bg-brand-100',
      roles: [ROLES.SUPER_ADMIN, ROLES.ORGANIZATION_ADMIN, ROLES.MANAGER, ROLES.DEALER],
    },
    {
      title: 'New Batch',
      desc: 'Flock placement & records',
      icon: Layers,
      path: '/batches',
      color: 'bg-emerald-50 text-emerald-700 hover:bg-emerald-100',
      roles: [ROLES.SUPER_ADMIN, ROLES.ORGANIZATION_ADMIN, ROLES.MANAGER, ROLES.DEALER, ROLES.FARMER],
    },
    {
      title: 'Record Poultry Sale',
      desc: 'Live bird harvest & lots',
      icon: TrendingUp,
      path: '/sale-lots',
      color: 'bg-sky-50 text-sky-700 hover:bg-sky-100',
      roles: [ROLES.SUPER_ADMIN, ROLES.ORGANIZATION_ADMIN, ROLES.MANAGER, ROLES.DEALER],
    },
    {
      title: 'Add Farmer',
      desc: 'Register poultry farmer',
      icon: Users,
      path: '/farmers',
      color: 'bg-amber-50 text-amber-700 hover:bg-amber-100',
      roles: [ROLES.SUPER_ADMIN, ROLES.ORGANIZATION_ADMIN, ROLES.MANAGER],
    },
    {
      title: 'Add Dealer',
      desc: 'Feed & supply partner',
      icon: Building2,
      path: '/dealers',
      color: 'bg-purple-50 text-purple-700 hover:bg-purple-100',
      roles: [ROLES.SUPER_ADMIN, ROLES.ORGANIZATION_ADMIN, ROLES.MANAGER],
    },
    {
      title: 'Stock Adjustment',
      desc: 'Company / dealer inventory',
      icon: Boxes,
      path: '/inventory',
      color: 'bg-indigo-50 text-indigo-700 hover:bg-indigo-100',
      roles: [ROLES.SUPER_ADMIN, ROLES.ORGANIZATION_ADMIN, ROLES.MANAGER],
    },
  ];

  const permittedActions = actions.filter((act) => hasAnyRole(act.roles));

  if (permittedActions.length === 0) return null;

  return (
    <Card>
      <CardHeader className="p-5">
        <div className="flex items-center gap-2">
          <Sparkles className="h-4 w-4 text-brand-600" />
          <CardTitle>Authorized Quick Actions</CardTitle>
        </div>
        <p className="text-xs text-slate-500">
          Fast shortcuts for permitted operational workflows
        </p>
      </CardHeader>

      <CardContent className="p-5 pt-0">
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
          {permittedActions.map((action, idx) => {
            const Icon = action.icon;
            return (
              <Link
                key={idx}
                to={action.path}
                className={`flex flex-col items-center justify-center text-center p-3.5 rounded-xl border border-slate-200/80 transition-all duration-150 hover:shadow-sm ${action.color} group`}
              >
                <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-white shadow-xs mb-2 group-hover:scale-105 transition-transform">
                  <Icon className="h-4 w-4" />
                </div>
                <span className="text-xs font-semibold text-slate-900 leading-tight">
                  {action.title}
                </span>
                <span className="text-[10px] text-slate-500 mt-0.5 line-clamp-1">
                  {action.desc}
                </span>
              </Link>
            );
          })}
        </div>
      </CardContent>
    </Card>
  );
}

export default QuickActions;
