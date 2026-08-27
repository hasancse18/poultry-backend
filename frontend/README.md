# PoultrySaas Frontend

Production-ready, modular React SPA frontend for the **Poultry Dealer-Farmer SaaS** ecosystem. Built with pure JavaScript (ESNext/JSX), Vite, Tailwind CSS, React Router v6, TanStack Query, React Hook Form, and Zod.

---

## 📋 Overview

PoultrySaas Frontend provides a clean, responsive, multi-tenant web dashboard for poultry dealers, farmers, brokers, and administrators. It connects directly to the Java 21 / Spring Boot 3.5 REST backend (`/api/v1/`).

### Phase Progress
- ✅ **Phase 1 — Authentication**: Complete. Session state, JWT Bearer interceptor, role guards (`SUPER_ADMIN`, `ORGANIZATION_ADMIN`, `MANAGER`, `DEALER`, `ACCOUNTANT`, `FARMER`), and React Hook Form + Zod login view.
- ✅ **Phase 2 — Dashboard**: Complete. Real-time metric cards, recent transactions, payments feed, inventory balances by stock point, sales tracking, authoritative outstanding balances, and role-aware quick actions.
- ✅ **Phase 3 — Super Admin + Organization + Initial User Management**: Live at `/super-admin`, `/super-admin/organizations`, `/super-admin/organizations/new`, `/super-admin/organizations/:id`, `/organization`, and `/organization/users`.
- 🚀 **Phase 4 — Dealers & Farmers Management**: Live at `/dealers`, `/dealers/new`, `/dealers/:id`, `/dealers/:id/edit`, `/farmers`, `/farmers/new`, `/farmers/:id`, `/farmers/:id/edit`.

---

## 🛠️ Tech Stack

| Technology | Role |
| --- | --- |
| **React 18 / 19 (JSX)** | Core UI library (JavaScript, NOT TypeScript) |
| **Vite** | Lightning-fast build tool and dev server |
| **React Router v6** | Client-side routing, protected and public route guards |
| **Tailwind CSS** | Utility-first styling with custom SaaS color palette |
| **Axios** | HTTP client with request/response interceptors |
| **TanStack Query v5** | Server-state management, query caching, mutation states |
| **React Hook Form** | High-performance, un-opinionated form state management |
| **Zod** | Schema validation with `@hookform/resolvers/zod` |
| **Lucide React** | Consistent, modern icon set |
| **clsx + tailwind-merge** | Conditional className merging |

---

## 📁 Directory Structure

```
frontend/
├── docs/                          # Architecture guides & development context
│   ├── FRONTEND_ARCHITECTURE.md   # Architectural principles, layers & conventions
│   └── STEP_CONTEXT.md            # Step-by-step progress & decision log
├── src/
│   ├── api/                       # API client, endpoints, query client config
│   │   ├── client.js              # Axios instance with interceptors
│   │   ├── endpoints.js           # API route constants
│   │   └── queryClient.js         # TanStack Query client configuration
│   ├── components/                # Reusable presentation components
│   │   ├── common/                # Button, Input, Select, Badge, Card, Modal, Table, Pagination
│   │   ├── feedback/              # LoadingState, Spinner, Skeleton, ErrorState, EmptyState
│   │   └── ui/                    # Avatar, Dropdown, Tabs, Tooltip
│   ├── constants/                 # Roles, navigation configs, app metadata
│   │   ├── app.js
│   │   ├── navigation.js
│   │   └── roles.js
│   ├── context/                 # React context providers (AuthContext)
│   ├── features/                  # Domain-driven feature hooks & components
│   │   ├── auth/                  # Authentication features & hooks
│   │   ├── dashboard/             # Dashboard widgets & services
│   │   ├── superAdmin/            # Super Admin platform pages & wizard
│   │   │   └── pages/             # SuperAdminDashboardPage, OrganizationsListPage, CreateOrganizationWizardPage, OrganizationDetailsPage
│   │   └── users/                 # Organization User Management
│   │       ├── components/        # CreateUserModal, EditUserModal, ResetPasswordModal
│   │       └── pages/             # UserManagementPage
│   ├── pages/                     # Routed page views
│   │   ├── auth/LoginPage.jsx     # Login view with RHF + Zod
│   │   ├── dashboard/DashboardPage.jsx # Phase 2 Dashboard at /dashboard
│   │   ├── organization/OrganizationProfilePage.jsx # Org Profile at /organization
│   │   └── error/                 # NotFound (404), Forbidden (403)
│   ├── routes/                    # Router configuration and guards
│   ├── schemas/                   # Zod validation schemas (organizationSchemas, userSchemas)
│   ├── services/                  # Backend REST API service layer (organizationService, userService, authService)
│   └── utils/                     # Utility functions
```

---

## 🚀 Getting Started

### Prerequisites
- **Node.js**: >= 18.0.0 (Node 20+ recommended)
- **npm**: >= 9.0.0

### 1. Installation
Navigate to the `frontend/` directory and install dependencies:
```bash
cd frontend
npm install
```

### 2. Environment Configuration
Ensure `VITE_API_BASE_URL` points to your active Spring Boot backend (default: `http://localhost:8080/api/v1`):
```env
VITE_API_BASE_URL=http://localhost:8080/api/v1
```

### 3. Running the Development Server
```bash
npm run dev
```
The application will start at `http://localhost:5173`.

---

## 🔒 Security & Multi-Tenancy Rules
- Normal organization users cannot change `organization_id`.
- Tenant isolation is strictly enforced by the Spring Boot backend (`tenantAccessService.requiredOrganizationId()`).
- Super Admin routes (`/super-admin/*`) are guarded by `SUPER_ADMIN` role checks and backend Spring Security (`@PreAuthorize("hasRole('SUPER_ADMIN')")`).
- Passwords are never logged or stored in plaintext; hashing is performed by BCrypt on the backend.
