# PoultrySaas Frontend Architecture & Standards

## 1. Architectural Philosophy

The PoultrySaas frontend is built as a maintainable, high-performance, single-page application (SPA) using React (pure JavaScript / JSX). It strictly enforces separation of concerns:
- **Zero Business Logic in UI Components**: Components only render presentation state and trigger callbacks/handlers.
- **Service & Hook Driven Data Access**: All server interaction is encapsulated in `services/` and consumed via TanStack Query custom hooks in `features/` or component wrappers.
- **Strict Backend Contract Fidelity**: We do not invent custom envelope schemas, query params, roles, or mock data. We consume the existing Spring Boot `ApiResponse<T>`, `PageResponse<T>`, and `ErrorResponse` structures directly.

---

## 2. Authentication & Role-Based Access Control

### 2.1 Verified Backend Roles
Derived directly from database migration `V2__roles_users.sql` and `Role` entity:
1. `SUPER_ADMIN` — Platform administrator managing all organizations (`/api/v1/organizations`).
2. `ORGANIZATION_ADMIN` — Tenant administrator managing users (`/api/v1/users`), dealers, farmers, products, and reports.
3. `MANAGER` — Tenant operations manager managing dealers, farmers, inventory, and reports.
4. `DEALER` — Dealer managing assigned farmers and creating vouchers.
5. `ACCOUNTANT` — Finance manager managing payments, ledgers, and financial reconciliation.
6. `FARMER` — Farmer viewing batches, vouchers, purchases, and personal ledger statements.

### 2.2 Platform vs. Tenant Role Separation (Phase 3)
- **Super Admin Platform Scope (`SUPER_ADMIN`)**:
  - Landing / Dashboard: `/super-admin`
  - Organization Registry: `/super-admin/organizations`
  - Organization & Initial User Wizard: `/super-admin/organizations/new`
  - Organization Details & Edit: `/super-admin/organizations/:id`
- **Tenant Scope (`ORGANIZATION_ADMIN`, `MANAGER`, `DEALER`, etc.)**:
  - Landing / Dashboard: `/dashboard`
  - Organization User Management: `/organization/users`
  - Tenant Business Modules: `/dealers`, `/farmers`, `/products`, `/batches`, `/vouchers`, `/sale-lots`, etc.

---

## 3. Organization & User Management Contract (Phase 3)

### 3.1 Organization Creation & Initial User Atomic Flow
- **Endpoint**: `POST /api/v1/organizations`
- **Payload (`OrganizationCreateRequest`)**:
  ```json
  {
    "name": "Sonali Poultry Ltd.",
    "code": "SONALI-AGRO",
    "type": "POULTRY_COMPANY",
    "contactName": "Hasan Kabir",
    "contactEmail": "hasan@sonaliagro.com",
    "contactPhone": "01711112233",
    "address": "Gazipur, Dhaka",
    "adminUsername": "sonali_admin",
    "adminPassword": "Password@123",
    "adminFullName": "Sonali Admin User",
    "adminEmail": "admin@sonaliagro.com",
    "adminPhone": "01711112233",
    "dealerPhone": null,
    "dealerNid": null,
    "dealerShopName": null
  }
  ```
- **Backend Atomic Actions**:
  1. Validates organization code and admin username uniqueness.
  2. Creates and saves `Organization`.
  3. Seeds standard product categories for the new tenant.
  4. If type is `DEALER`, creates a default `Dealer` record.
  5. Hashes password with BCrypt and creates the initial `User` with role `ORGANIZATION_ADMIN` (and `DEALER` if dealer type).
  6. Returns `OrganizationResponse` with `id`, `adminUserId`, `adminUsername`, `dealerId`.

### 3.2 Tenant User Management (`/api/v1/users`)
- **Endpoints**:
  - `GET /api/v1/users?search=&page=0&size=20&sort=` (Scoped to caller's `organizationId`)
  - `POST /api/v1/users` (Create user within caller's `organizationId`)
  - `GET /api/v1/users/{id}` (Get user within caller's `organizationId`)
  - `PUT /api/v1/users/{id}` (Update full name, email, phone, roles, status)
  - `DELETE /api/v1/users/{id}` (Soft deactivation)
  - `PUT /api/v1/users/{id}/password` (Password reset)
