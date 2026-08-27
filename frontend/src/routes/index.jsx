import React from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import { ProtectedRoute } from './ProtectedRoute';
import { PublicRoute } from './PublicRoute';
import { DashboardLayout } from '../layouts/DashboardLayout';
import { AuthLayout } from '../layouts/AuthLayout';
import { LoginPage } from '../pages/auth/LoginPage';
import { RegisterOrganizationPage } from '../pages/auth/RegisterOrganizationPage';
import { DashboardPage } from '../pages/dashboard/DashboardPage';
import { SuperAdminDashboardPage } from '../features/superAdmin/pages/SuperAdminDashboardPage';
import { OrganizationsListPage } from '../features/superAdmin/pages/OrganizationsListPage';
import { CreateOrganizationWizardPage } from '../features/superAdmin/pages/CreateOrganizationWizardPage';
import { OrganizationDetailsPage } from '../features/superAdmin/pages/OrganizationDetailsPage';
import { UserManagementPage } from '../features/users/pages/UserManagementPage';
import { OrganizationProfilePage } from '../pages/organization/OrganizationProfilePage';
import { DealersListPage } from '../features/dealers/pages/DealersListPage';
import { CreateDealerPage } from '../features/dealers/pages/CreateDealerPage';
import { EditDealerPage } from '../features/dealers/pages/EditDealerPage';
import { DealerDetailsPage } from '../features/dealers/pages/DealerDetailsPage';
import { FarmersListPage } from '../features/farmers/pages/FarmersListPage';
import { CreateFarmerPage } from '../features/farmers/pages/CreateFarmerPage';
import { EditFarmerPage } from '../features/farmers/pages/EditFarmerPage';
import { FarmerDetailsPage } from '../features/farmers/pages/FarmerDetailsPage';
import { FarmerLedgerPage } from '../features/farmers/pages/FarmerLedgerPage';
import { ProductsListPage } from '../features/products/pages/ProductsListPage';
import { CreateProductPage } from '../features/products/pages/CreateProductPage';
import { EditProductPage } from '../features/products/pages/EditProductPage';
import { ProductDetailsPage } from '../features/products/pages/ProductDetailsPage';
import { InventoryOverviewPage } from '../features/inventory/pages/InventoryOverviewPage';
import { InventoryDetailsPage } from '../features/inventory/pages/InventoryDetailsPage';
import { InventoryTransactionsPage } from '../features/inventory/pages/InventoryTransactionsPage';
import { VouchersListPage } from '../features/vouchers/pages/VouchersListPage';
import { CreateVoucherPage } from '../features/vouchers/pages/CreateVoucherPage';
import { EditVoucherPage } from '../features/vouchers/pages/EditVoucherPage';
import { VoucherDetailsPage } from '../features/vouchers/pages/VoucherDetailsPage';
import { PaymentsOverviewPage } from '../features/payments/pages/PaymentsOverviewPage';
import { BatchesListPage } from '../features/batches/pages/BatchesListPage';
import { CreateBatchPage } from '../features/batches/pages/CreateBatchPage';
import { BatchDetailsPage } from '../features/batches/pages/BatchDetailsPage';
import { ModulePlaceholderPage } from '../pages/placeholder/ModulePlaceholderPage';
import { NotFoundPage } from '../pages/error/NotFoundPage';
import { ForbiddenPage } from '../pages/error/ForbiddenPage';
import { useAuth } from '../features/auth/hooks/useAuth';
import { ROLES } from '../constants/roles';
import { API_ENDPOINTS } from '../api/endpoints';

function RootRedirect() {
  const { isSuperAdmin } = useAuth();
  return <Navigate to={isSuperAdmin ? '/super-admin' : '/dashboard'} replace />;
}

function TenantDashboardGuard() {
  const { isSuperAdmin } = useAuth();
  if (isSuperAdmin) {
    return <Navigate to="/super-admin" replace />;
  }
  return <DashboardPage />;
}

export function AppRoutes() {
  return (
    <Routes>
      {/* Public Auth & Registration Routes */}
      <Route element={<PublicRoute />}>
        <Route element={<AuthLayout />}>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterOrganizationPage />} />
          <Route path="/create-organization" element={<RegisterOrganizationPage />} />
        </Route>
      </Route>

      {/* Protected SaaS Layout Routes */}
      <Route element={<ProtectedRoute />}>
        <Route element={<DashboardLayout />}>
          {/* Intelligent Root redirect */}
          <Route path="/" element={<RootRedirect />} />

          {/* Super Admin Platform Routes */}
          <Route element={<ProtectedRoute allowedRoles={[ROLES.SUPER_ADMIN]} />}>
            <Route path="/super-admin" element={<SuperAdminDashboardPage />} />
            <Route path="/super-admin/organizations" element={<OrganizationsListPage />} />
            <Route
              path="/super-admin/organizations/new"
              element={<CreateOrganizationWizardPage />}
            />
            <Route
              path="/super-admin/organizations/:id"
              element={<OrganizationDetailsPage />}
            />
          </Route>

          {/* Tenant Dashboard (Tenant Users: Org Admin, Manager, Dealer, Farmer, etc.) */}
          <Route path="/dashboard" element={<TenantDashboardGuard />} />

          {/* Organization Profile */}
          <Route path="/organization" element={<OrganizationProfilePage />} />

          {/* Tenant User Management (Organization Admin) */}
          <Route
            element={<ProtectedRoute allowedRoles={[ROLES.ORGANIZATION_ADMIN]} />}
          >
            <Route path="/organization/users" element={<UserManagementPage />} />
            <Route path="/users" element={<Navigate to="/organization/users" replace />} />
          </Route>

          {/* PHASE 4: DEALERS MODULE */}
          <Route
            element={
              <ProtectedRoute
                allowedRoles={[
                  ROLES.ORGANIZATION_ADMIN,
                  ROLES.MANAGER,
                  ROLES.ACCOUNTANT,
                  ROLES.DEALER,
                ]}
              />
            }
          >
            <Route path="/dealers" element={<DealersListPage />} />
            <Route path="/dealers/new" element={<CreateDealerPage />} />
            <Route path="/dealers/:id" element={<DealerDetailsPage />} />
            <Route path="/dealers/:id/edit" element={<EditDealerPage />} />
          </Route>

          {/* PHASE 4: FARMERS MODULE */}
          <Route
            element={
              <ProtectedRoute
                allowedRoles={[
                  ROLES.ORGANIZATION_ADMIN,
                  ROLES.MANAGER,
                  ROLES.ACCOUNTANT,
                  ROLES.DEALER,
                  ROLES.FARMER,
                ]}
              />
            }
          >
            <Route path="/farmers" element={<FarmersListPage />} />
            <Route path="/farmers/new" element={<CreateFarmerPage />} />
            <Route path="/farmers/:id" element={<FarmerDetailsPage />} />
            <Route path="/farmers/:id/edit" element={<EditFarmerPage />} />
            <Route path="/farmers/:id/ledger" element={<FarmerLedgerPage />} />
          </Route>

          {/* PHASE 5: PRODUCTS MODULE */}
          <Route
            element={
              <ProtectedRoute
                allowedRoles={[
                  ROLES.ORGANIZATION_ADMIN,
                  ROLES.MANAGER,
                  ROLES.ACCOUNTANT,
                  ROLES.DEALER,
                  ROLES.FARMER,
                ]}
              />
            }
          >
            <Route path="/products" element={<ProductsListPage />} />
            <Route path="/products/new" element={<CreateProductPage />} />
            <Route path="/products/:id" element={<ProductDetailsPage />} />
            <Route path="/products/:id/edit" element={<EditProductPage />} />
          </Route>

          {/* PHASE 5: INVENTORY & STOCK POINTS MODULE */}
          <Route
            element={
              <ProtectedRoute
                allowedRoles={[
                  ROLES.ORGANIZATION_ADMIN,
                  ROLES.MANAGER,
                  ROLES.ACCOUNTANT,
                  ROLES.DEALER,
                ]}
              />
            }
          >
            <Route path="/inventory" element={<InventoryOverviewPage />} />
            <Route path="/inventory/transactions" element={<InventoryTransactionsPage />} />
            <Route path="/inventory/:id" element={<InventoryDetailsPage />} />
          </Route>

          {/* PHASE 6: VOUCHERS MODULE */}
          <Route
            element={
              <ProtectedRoute
                allowedRoles={[
                  ROLES.ORGANIZATION_ADMIN,
                  ROLES.MANAGER,
                  ROLES.ACCOUNTANT,
                  ROLES.DEALER,
                  ROLES.FARMER,
                ]}
              />
            }
          >
            <Route path="/vouchers" element={<VouchersListPage />} />
            <Route path="/vouchers/new" element={<CreateVoucherPage />} />
            <Route path="/vouchers/:id" element={<VoucherDetailsPage />} />
            <Route path="/vouchers/:id/edit" element={<EditVoucherPage />} />
          </Route>

          {/* PHASE 6: PAYMENTS MODULE */}
          <Route
            element={
              <ProtectedRoute
                allowedRoles={[
                  ROLES.ORGANIZATION_ADMIN,
                  ROLES.MANAGER,
                  ROLES.ACCOUNTANT,
                  ROLES.DEALER,
                  ROLES.FARMER,
                ]}
              />
            }
          >
            <Route path="/payments" element={<PaymentsOverviewPage />} />
          </Route>

          {/* PHASE 7: FARMER OPERATIONS & BATCHES MODULE */}
          <Route
            element={
              <ProtectedRoute
                allowedRoles={[
                  ROLES.ORGANIZATION_ADMIN,
                  ROLES.MANAGER,
                  ROLES.ACCOUNTANT,
                  ROLES.DEALER,
                  ROLES.FARMER,
                ]}
              />
            }
          >
            <Route path="/batches" element={<BatchesListPage />} />
            <Route path="/batches/new" element={<CreateBatchPage />} />
            <Route path="/batches/:id" element={<BatchDetailsPage />} />
          </Route>

          {/* Other Business Modules (Upcoming Phases) */}
          {/* Sale Lots Module */}
          <Route
            path="/sale-lots"
            element={
              <ModulePlaceholderPage
                title="Sale Lots"
                subtitle="Bird harvesting, bird weights, prices, and dealer/farmer credits"
                endpoint={API_ENDPOINTS.SALE_LOTS.BASE}
                moduleKey="sale-lots"
              />
            }
          />

          {/* Brokers Module */}
          <Route
            path="/brokers"
            element={
              <ModulePlaceholderPage
                title="Brokers"
                subtitle="Poultry wholesale brokers, sale allocations, and settlement ledgers"
                endpoint={API_ENDPOINTS.BROKERS.BASE}
                moduleKey="brokers"
              />
            }
          />

          {/* Returns Module */}
          <Route
            path="/returns"
            element={
              <ModulePlaceholderPage
                title="Product Returns"
                subtitle="Farmer feed/medicine return requests, approval lifecycle, and inventory restock"
                endpoint={API_ENDPOINTS.RETURNS.BASE}
                moduleKey="returns"
              />
            }
          />
        </Route>
      </Route>

      {/* Error & Fallback Routes */}
      <Route path="/403" element={<ForbiddenPage />} />
      <Route path="/404" element={<NotFoundPage />} />
      <Route path="*" element={<Navigate to="/404" replace />} />
    </Routes>
  );
}

export default AppRoutes;
