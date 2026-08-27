# PoultrySaas Frontend Step-by-Step Context Log

This document records the context, design decisions, and progress of every implementation step in the PoultrySaas frontend project.

---

## Step 0: Backend Investigation & Contract Analysis
- **Context**: Explored Java 21 / Spring Boot 3.5 backend codebase (`com.poultrysaas`).
- **Key Findings**:
  - Base API URL: `/api/v1/`
  - Global envelope: `ApiResponse<T>` with `{ success, message, data }`
  - Paginated envelope: `PageResponse<T>` with `{ content, totalElements, totalPages, number, size }`
  - Error envelope: `ErrorResponse` with `{ success: false, message, code, timestamp, path }`
  - Authentication: `POST /api/v1/auth/login` returning `{ accessToken, tokenType, expiresIn }`
  - Current user query: `GET /api/v1/auth/me` returning `{ id, username, fullName, email, phone, organizationId, dealerId, farmerId, roles, status }`
  - Database roles identified (`V2__roles_users.sql`): `SUPER_ADMIN`, `ORGANIZATION_ADMIN`, `MANAGER`, `DEALER`, `ACCOUNTANT`, `FARMER`

---

## Step 1: Pre-Coding Documentation & Project Scaffold Setup
- Authored initial README, architecture guide, and step context log.
- Configured Vite, Tailwind CSS, PostCSS, React Router v6.

---

## Step 2: Core Infrastructure (API, Utilities, Context, Constants)
- Implemented Axios client with Bearer interceptor, central error handler, role constants, and AuthContext.

---

## Step 3: UI Design System & Feedback Components
- Implemented Button, Input, Select, Badge, Card, Modal, Table, Pagination, LoadingState, ErrorState, EmptyState.

---

## Step 4: Responsive Layouts & Navigation
- Implemented DashboardLayout, Sidebar, TopNav, and AuthLayout.

---

## Step 5: Routing & Initial Pages
- Implemented protected/public route wrappers, LoginPage, and DashboardOverview.

---

## Step 6: Phase 1 — Authentication Module Complete
- Connected to `/api/v1/auth/login` and `/api/v1/auth/me` with Zod validation, role helpers, and error mapping.

---

## Step 7: Phase 2 — Dashboard Implementation Complete
- Implemented SummaryCards, RecentTransactions, RecentPayments, InventorySummary, SalesSummary, OutstandingSummary, and QuickActions at `/dashboard`.

---

## Step 8: Phase 3 — Super Admin & Organization Management Complete
- Implemented `/super-admin`, `/super-admin/organizations`, `/super-admin/organizations/new`, `/super-admin/organizations/:id`, `/organization`, and `/organization/users`.
- Added public self-service organization registration (`/register`).

---

## Step 9: Phase 4 — Dealer & Farmer Management
- **Context & Backend API Contracts**:
  - **Dealer Endpoints**:
    - `GET /api/v1/dealers` (PageResponse, search, status, page, size, sort)
    - `POST /api/v1/dealers` (DealerCreateRequest: name, username, password, email, phone, address, nid, shopName, creditLimit)
    - `GET /api/v1/dealers/{id}` (DealerResponse: includes userId, username, email)
    - `PUT /api/v1/dealers/{id}` (DealerUpdateRequest: name, email, newPassword, phone, address, nid, shopName, creditLimit, status)
    - `DELETE /api/v1/dealers/{id}` (Deactivate dealer & linked user)
  - **Farmer Endpoints**:
    - `GET /api/v1/farmers` (PageResponse, dealerId, search, status, page, size, sort)
    - `POST /api/v1/farmers` (FarmerCreateRequest: dealerId, name, username, password, email, phone, address, village, nid)
    - `GET /api/v1/farmers/{id}` (FarmerResponse: includes userId, username, email)
    - `PUT /api/v1/farmers/{id}` (FarmerUpdateRequest: dealerId, name, email, newPassword, phone, address, village, nid, status)
    - `DELETE /api/v1/farmers/{id}` (Deactivate farmer & linked user)
    - `GET /api/v1/farmers/{id}/outstanding` (Outstanding balance)
    - `GET /api/v1/farmers/{id}/ledger` (Farmer running ledger)

---

## Step 10: Unified Dealer & Farmer Creation & Automatic Login Provisioning
- **Architectural Unification**:
  - Dealers can **ONLY** be created from the **Dealers** module (`/dealers/new`). Creation atomically creates the `Dealer` business profile and provisions the `User` account with role `DEALER` and `dealerId = dealer.id`.
  - Farmers can **ONLY** be created from the **Farmers** module (`/farmers/new`). Creation atomically creates the `Farmer` profile and provisions the `User` account with role `FARMER`, `farmerId = farmer.id`, and `dealerId = farmer.dealerId`.
  - Team & Users (`/organization/users`) is dedicated solely to internal organization staff (`ORGANIZATION_ADMIN`, `MANAGER`, `ACCOUNTANT`).
  - Update APIs allow inline password resets and automatic status synchronization across business entities and auth user accounts.
