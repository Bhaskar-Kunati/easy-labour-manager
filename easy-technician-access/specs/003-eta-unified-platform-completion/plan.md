# Implementation Plan: EasyTechnician Unified Web Platform Completion (Feature 003)

**Feature Branch**: `003-eta-unified-platform-completion`
**Spec File**: [spec.md](spec.md)
**Created**: November 28, 2026

## Technical Context

- **Framework**: Next.js 14 App Router (React 18, TypeScript).
- **Styling**: Tailwind CSS, Lucide React icons.
- **State & Data Fetching**: TanStack React Query, Axios.
- **Validation & Forms**: Zod v3, React Hook Form v7, `@hookform/resolvers`.
- **Testing**: Jest, React Testing Library.
- **Scope**: Unified single-page web application supporting Public (`/`), Auth (`/login`, `/register`), Customer (`/customer/*`), Technician (`/technician/*`), and Admin (`/admin/*`) portals with HttpOnly cookie session security and backend microservice integration.

## Constitution & Constraints Check

- Compliant with Next.js 14 App Router best practices, Tailwind CSS styling conventions, TypeScript type safety, and security mandates.
- Reuses existing components (`Navbar`, `Footer`, `ErrorBanner`, `HeroSection`, `ServiceCatalogGrid`, etc.), auth utilities, and API client.
- Strictly adheres to read-only boundaries for backend and Android projects.

---

## Architectural Decisions & Design

### 1. Authentication & Session Security (Route Handlers + HttpOnly Cookies)
- **Design**: Introduce Next.js Route Handlers (`src/app/api/auth/login/route.ts`, `logout/route.ts`, `refresh/route.ts`) to act as the secure server-side authentication proxy.
- **HttpOnly Cookies**: Upon successful login, the Route Handler securely sets `eta_session` as an HttpOnly, Secure (in production), SameSite=Lax cookie.
- **Middleware**: Next.js middleware inspects `eta_session` cookie presence and decodes role claims (or validates against backend session) to protect `/customer/*`, `/technician/*`, and `/admin/*` routes. Client-side JavaScript never accesses raw tokens.
- **Environment Mock Mode**: Controlled via `NEXT_PUBLIC_ENABLE_MOCKS=true` in development/demo mode, with automatic strict rejection in `NODE_ENV=production`.

### 2. Unified Portal Layout & Role Routing
- **Layouts**:
  - `src/app/customer/layout.tsx`: Customer navigation & sidebar.
  - `src/app/technician/layout.tsx`: Technician navigation & availability toggle.
  - `src/app/admin/layout.tsx`: Administrative sidebar and top bar with platform metrics quick view.

### 3. Admin Portal Implementation Strategy
- **Routes**:
  - `/admin/dashboard`: Platform overview statistics and recent activities.
  - `/admin/customers`: Customer user management list.
  - `/admin/technicians`: Technician verification and skill management.
  - `/admin/bookings`: Global booking oversight and status monitoring.
  - `/admin/payments`: Transaction history and payment monitoring.
  - `/admin/wallets`: Wallet balances and payout oversight.
  - `/admin/announcements`: Admin broadcast announcement manager using `notification-service`.
- **API Gaps Handling**: For analytics and statistics endpoints where backend service aggregations are partial, provide graceful fallback reporting or clear administrative notice.

---

## Implementation Phases

### Phase 1: Authentication Hardening & Session Security
- Implement Next.js Route Handlers for login, register, and logout proxying.
- Implement HttpOnly cookie setting and secure cookie configuration.
- Update Next.js middleware (`src/middleware.ts`) for robust server-side role validation (`ROLE_CUSTOMER`, `ROLE_WORKER`, `ROLE_ADMIN`).
- Remove insecure `localStorage` token exposure where applicable, substituting server cookie proxying.

### Phase 2: Customer Portal Completion
- Finalize service catalog browsing and filter mechanics.
- Complete booking creation flow with address selection and scheduling.
- Integrate real-time booking status list and payment history.
- Implement Zod validation and inline error messaging for all customer forms.

### Phase 3: Technician Portal Completion
- Complete technician profile, skills, and availability management.
- Implement assigned job list, job acceptance (`ACCEPTED`), and status progression (`IN_PROGRESS`, `COMPLETED`).
- Complete wallet and earnings history views.

### Phase 4: Admin Portal Development (`/admin/*`)
- Build unified `/admin/layout.tsx` and admin navigation components.
- Implement `/admin/dashboard`, `/admin/customers`, `/admin/technicians`, `/admin/bookings`, `/admin/payments`, `/admin/wallets`, and `/admin/announcements`.
- Integrate `notification-service` admin announcement API (`/api/v1/admin/announcements`).

### Phase 5: Non-Functional Hardening & Testing
- Add loading skeletons (`SkeletonLoader` components) across all data-fetching views.
- Implement React Error Boundaries for runtime error recovery.
- Verify WCAG 2.2 AA accessibility standards (keyboard navigation, focus rings, ARIA labels).
- Run Jest test suites (`npm test`) and production build validation (`npm run build`).

---

## Testing Strategy

- **Unit Tests**: Test Zod validation schemas, form components, and auth helper utilities using Jest and React Testing Library.
- **Integration Tests**: Verify API client request interceptors, Route Handler auth proxying, and middleware redirection rules.
- **Accessibility Checks**: Ensure keyboard navigation and screen-reader accessibility for all modal and form components.
- **Build Validation**: Execute `npm exec tsc --noEmit`, `npm test`, and `npm run build` to guarantee zero compilation errors.
