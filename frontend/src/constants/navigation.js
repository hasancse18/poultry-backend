import {
  LayoutDashboard,
  Building2,
  Building,
  Users,
  Layers,
  FileText,
  CreditCard,
  TrendingUp,
  Briefcase,
  Boxes,
  Package,
  RotateCcw,
  ShieldCheck,
  Shield,
} from 'lucide-react';
import { ROLES } from './roles';

export const NAVIGATION_ITEMS = [
  // Super Admin Platform Navigation
  {
    title: 'Platform Overview',
    path: '/super-admin',
    icon: Shield,
    roles: [ROLES.SUPER_ADMIN],
  },
  {
    title: 'Organizations',
    path: '/super-admin/organizations',
    icon: Building2,
    roles: [ROLES.SUPER_ADMIN],
  },

  // Tenant Operations Navigation
  {
    title: 'Operations Dashboard',
    path: '/dashboard',
    icon: LayoutDashboard,
    roles: [
      ROLES.ORGANIZATION_ADMIN,
      ROLES.MANAGER,
      ROLES.DEALER,
      ROLES.ACCOUNTANT,
      ROLES.FARMER,
    ],
  },
  {
    title: 'Organization Profile',
    path: '/organization',
    icon: Building,
    roles: [
      ROLES.ORGANIZATION_ADMIN,
      ROLES.MANAGER,
      ROLES.DEALER,
      ROLES.ACCOUNTANT,
      ROLES.FARMER,
    ],
  },
  {
    title: 'Team & Users',
    path: '/organization/users',
    icon: Users,
    roles: [ROLES.ORGANIZATION_ADMIN],
  },
  {
    title: 'Dealers',
    path: '/dealers',
    icon: Building2,
    roles: [ROLES.ORGANIZATION_ADMIN, ROLES.MANAGER],
  },
  {
    title: 'Farmers',
    path: '/farmers',
    icon: Users,
    roles: [
      ROLES.ORGANIZATION_ADMIN,
      ROLES.MANAGER,
      ROLES.DEALER,
      ROLES.ACCOUNTANT,
    ],
  },
  {
    title: 'Batches',
    path: '/batches',
    icon: Layers,
    roles: [
      ROLES.ORGANIZATION_ADMIN,
      ROLES.MANAGER,
      ROLES.DEALER,
      ROLES.FARMER,
    ],
  },
  {
    title: 'Vouchers',
    path: '/vouchers',
    icon: FileText,
    roles: [
      ROLES.ORGANIZATION_ADMIN,
      ROLES.MANAGER,
      ROLES.DEALER,
      ROLES.ACCOUNTANT,
      ROLES.FARMER,
    ],
  },
  {
    title: 'Payments',
    path: '/payments',
    icon: CreditCard,
    roles: [
      ROLES.ORGANIZATION_ADMIN,
      ROLES.MANAGER,
      ROLES.ACCOUNTANT,
      ROLES.DEALER,
      ROLES.FARMER,
    ],
  },
  {
    title: 'Sale Lots',
    path: '/sale-lots',
    icon: TrendingUp,
    roles: [
      ROLES.ORGANIZATION_ADMIN,
      ROLES.MANAGER,
      ROLES.DEALER,
      ROLES.ACCOUNTANT,
      ROLES.FARMER,
    ],
  },
  {
    title: 'Brokers',
    path: '/brokers',
    icon: Briefcase,
    roles: [
      ROLES.ORGANIZATION_ADMIN,
      ROLES.MANAGER,
      ROLES.ACCOUNTANT,
      ROLES.DEALER,
    ],
  },
  {
    title: 'Inventory',
    path: '/inventory',
    icon: Boxes,
    roles: [
      ROLES.ORGANIZATION_ADMIN,
      ROLES.MANAGER,
      ROLES.ACCOUNTANT,
      ROLES.DEALER,
    ],
  },
  {
    title: 'Products',
    path: '/products',
    icon: Package,
    roles: [
      ROLES.ORGANIZATION_ADMIN,
      ROLES.MANAGER,
      ROLES.ACCOUNTANT,
      ROLES.DEALER,
      ROLES.FARMER,
    ],
  },
  {
    title: 'Returns',
    path: '/returns',
    icon: RotateCcw,
    roles: [
      ROLES.ORGANIZATION_ADMIN,
      ROLES.MANAGER,
      ROLES.DEALER,
      ROLES.FARMER,
    ],
  },
];
