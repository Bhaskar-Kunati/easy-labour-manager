# Feature Specification: EasyTechnician Unified Web Platform Completion (Feature 003)

**Feature Branch**: `003-eta-unified-platform-completion`

**Created**: November 28, 2026

**Status**: Draft

**Input**: User description: "Update Feature 003 specification based on the completed Specification Quality Audit. Feature: EasyTechnician Unified Web Platform Completion. Location: easy-technician-access/specs/003-eta-unified-platform-completion/. Make only the specification corrections listed: Authentication and Session Security, Admin API Mapping, Mock Data and Production Behavior, Non-Functional Requirements, and Requirements Checklist."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Secure Unified Authentication & Role-Based Access Control (Priority: P1)
As a platform user (Customer, Technician, or Administrator), I want secure authentication, session persistence using HttpOnly secure cookies managed by Next.js Route Handlers, role validation in Next.js middleware, token refresh management, and seamless logout flows, so that my account and role-restricted routes remain fully protected against unauthorized access and XSS token theft.

**Why this priority**: Foundational security requirement for a multi-tenant unified web platform.

**Independent Test**: Log in with valid Customer credentials and attempt to access `/admin/dashboard` (expect redirect to login or 403 Forbidden); log in as Administrator and verify successful access to `/admin/*` routes.

**Acceptance Scenarios**:
1. **Given** a guest user, **When** they navigate to `/customer/dashboard`, `/technician/dashboard`, or `/admin/dashboard`, **Then** middleware redirects them to `/login`.
2. **Given** a successfully authenticated user, **When** they log out via the logout endpoint, **Then** HttpOnly session cookies are cleared securely and they are redirected to the public homepage.
3. **Given** a session token expires, **When** a protected API request is made, **Then** the Next.js Route Handler attempts backend token refresh; if refresh succeeds, the request completes; if refresh fails or the refresh token expires, the session is terminated and the user is redirected to `/login`.

---

### User Story 2 - Complete Customer Portal & Booking Workflows (Priority: P1)
As a customer, I want a fully integrated customer portal to browse the service catalog, create service bookings with address and time selection, view real-time booking status updates, make secure payments, and submit reviews, connected directly to backend services with strict environment error boundaries.

**Why this priority**: Direct revenue-generating capability of the platform.

**Independent Test**: Log in as a customer, create a new booking, view it in the bookings list, make a payment, and verify updates persist via backend APIs.

**Acceptance Scenarios**:
1. **Given** an authenticated customer, **When** they submit a service booking form, **Then** the booking is created via `/api/v1/bookings` and appears on their dashboard.
2. **Given** an active booking, **When** the assigned technician updates the job status, **Then** the customer portal reflects the live status change.

---

### User Story 3 - Complete Technician Job Management Workflows (Priority: P2)
As a technician, I want to manage my profile, update my service skills and availability, view assigned job requests, accept or reject jobs, update job progress stages, and review my earnings/wallet history, so that I can efficiently execute field operations.

**Why this priority**: Essential supply-side operational interface.

**Independent Test**: Log in as a technician, accept an incoming job, transition its status through completion, and verify earnings credited to the wallet.

**Acceptance Scenarios**:
1. **Given** an authenticated technician, **When** they view available or assigned jobs, **Then** they can accept or update job statuses (`ACCEPTED`, `IN_PROGRESS`, `COMPLETED`).
2. **Given** completed jobs, **When** the technician checks their wallet, **Then** earned payouts are accurately displayed.

---

### User Story 4 - Comprehensive Admin Portal Operations (Priority: P2)
As an administrator, I want a dedicated administrative portal (`/admin/*`) featuring platform analytics, customer and technician management, booking oversight, payment monitoring, wallet/payout oversight, and administrative announcement broadcasting, mapped accurately against existing backend microservice contracts and explicitly identifying any backend gaps.

**Why this priority**: Enables platform governance and operational oversight.

**Independent Test**: Log in with an admin account, view platform statistics, manage user records, and dispatch a broadcast announcement via `/api/v1/admin/announcements`.

**Acceptance Scenarios**:
1. **Given** an authenticated administrator, **When** they access `/admin/dashboard`, **Then** available platform metrics and announcements are displayed according to verified backend API availability.
2. **Given** an admin announcement form, **When** submitted, **Then** broadcast notifications are dispatched to targeted customer or worker segments via `notification-service`.

---

### User Story 5 - Real-Time Tracking & Push Notification Synchronization (Priority: P3)
As a customer or technician, I want real-time tracking updates and in-app notification synchronization, so that service milestones and live worker locations are visible instantly.

**Why this priority**: Enhances user engagement and situational awareness.

**Independent Test**: Trigger a tracking update event and verify that the UI updates location data in real time.

**Acceptance Scenarios**:
1. **Given** an active service booking in progress, **When** tracking milestone events occur, **Then** the customer view updates accordingly.

---

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001 (Unified Routing & Portal Segregation)**: The application MUST provide unified routing under `easy-technician-access` supporting public (`/`), auth (`/login`, `/register`), customer (`/customer/*`), technician (`/technician/*`), and admin (`/admin/*`) portals.
- **FR-002 (Authentication & Session Security)**:
  - Next.js Route Handlers (`/api/auth/*`) MUST act as the browser-facing authentication and session boundary.
  - Upon successful backend authentication (`/api/v1/auth/login`), Next.js Route Handlers MUST set HttpOnly secure cookies containing session tokens.
  - Cookie attributes MUST be strictly configured based on environment: `HttpOnly`, `Secure` (in production), `SameSite=Lax` (or `Strict`), `Path=/`, and appropriate max-age/expiry.
  - Token refresh behavior MUST rely on backend refresh API endpoints (if supported by backend; if backend lacks a dedicated refresh endpoint, session expiration triggers re-login).
  - Session expiry handling MUST automatically terminate sessions and redirect users to `/login` upon expiration or 401 Unauthorized responses.
  - Logout behavior MUST clear session cookies and invoke backend token invalidation endpoints where available.
  - Unauthorized (401) and Forbidden (403) access attempts MUST be caught by middleware and error boundaries, routing users to `/login` or an access-denied state based on role (`ROLE_CUSTOMER`, `ROLE_WORKER`, `ROLE_ADMIN`).
  - Client-side JavaScript MUST NEVER have direct access to raw JWT or refresh tokens (stored exclusively in HttpOnly cookies).
- **FR-003 (Environment & Mock Data Policy)**:
  - Production builds MUST NOT silently fall back to mock data when backend requests fail.
  - Backend errors MUST be surfaced through appropriate user-facing error states (e.g., `ErrorBanner`, toast notifications).
  - Development/demo mock data MUST be explicitly enabled through configuration flags (e.g., `NEXT_PUBLIC_ENABLE_MOCKS=true`).
  - When mock data is active, the UI MUST display a clear visual indicator distinguishing mock responses from real API responses.
  - Production configuration (`NODE_ENV=production`) MUST reject or disable mock mode entirely.
  - Unit and integration tests MAY use controlled test fixtures and mocks.
- **FR-004 (Admin Portal Capability-to-Backend API Mapping)**:
  The Admin Portal MUST implement features mapped against the actual backend microservice capabilities as follows:

| Admin Capability | Existing Backend Service | Verified Endpoint & Method | Required Role | Contract Availability | Gateway Aggregation Required | API Gap Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Dashboard Analytics** | `admin-service` / `user-service` | `/api/v1/admin/stats` (Hypothetical / Partial) | `ROLE_ADMIN` | Partial / Service-dependent | Yes | **API Gap**: Backend lacks unified metrics endpoint; requires gateway aggregation or direct service queries. |
| **Customer Management** | `user-service` | `/api/v1/users/customers` (or equivalent) | `ROLE_ADMIN` | Exists in user-service | No | **Verified**: Supported by user-service. |
| **Technician Management** | `user-service` / `catalog-service` | `/api/v1/users/technicians` | `ROLE_ADMIN` | Exists in user-service | No | **Verified**: Supported by user-service. |
| **Booking Oversight** | `booking-service` | `/api/v1/bookings` (Admin view) | `ROLE_ADMIN` | Exists in booking-service | No | **Verified**: Supported by booking-service. |
| **Payment Monitoring** | `payment-service` | `/api/v1/payments` | `ROLE_ADMIN` | Exists in payment-service | No | **Verified**: Supported by payment-service. |
| **Wallet & Payout Oversight** | `wallet-service` | `/api/v1/wallets` | `ROLE_ADMIN` | Exists in wallet-service | No | **Verified**: Supported by wallet-service. |
| **Announcements** | `notification-service` | `/api/v1/admin/announcements` | `ROLE_ADMIN` | Verified in Feature 017/018 | No | **Verified**: Fully implemented and tested. |

- **FR-005 (Form Validation & Validation Messages)**: All user-facing forms MUST be validated using Zod schemas integrated with React Hook Form, providing clear, accessible inline validation error messages.

### Non-Functional Requirements (NFRs)

- **NFR-001 (Performance & Loading States)**: All asynchronous page components and data-fetching views MUST display responsive skeleton loaders or loading indicators during data retrieval.
- **NFR-002 (Error Resilience)**: React Error Boundaries MUST catch rendering and runtime errors gracefully, presenting a fallback UI with a retry action without crashing the application.
- **NFR-003 (Accessibility - WCAG 2.2 AA)**: The web application MUST target WCAG 2.2 AA compliance, ensuring keyboard navigation, visible focus indicators, appropriate ARIA labels, and accessible form controls across all portals.
- **NFR-004 (Responsiveness)**: Layouts MUST be fully responsive across mobile devices (320px+), tablets, and desktop viewports using Tailwind CSS grid and flexbox primitives.
- **NFR-005 (Automated Testing)**: Critical authentication flows, form validations, and error boundaries MUST be covered by automated Jest and React Testing Library unit/integration tests.

### Success Criteria

- **Measurable Outcomes**:
  - 100% test coverage for authentication route handlers and middleware redirection logic.
  - Successful execution of TypeScript check (`tsc --noEmit`), Jest test suite (`npm test`), and Next.js production build (`npm run build`).
  - Zero exposure of JWT tokens to client-side JavaScript storage (localStorage).
  - Zero unauthorized access to administrative or role-restricted routes.
