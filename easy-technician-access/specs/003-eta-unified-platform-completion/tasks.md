# Tasks: EasyTechnician Unified Web Platform Completion (Feature 003)

**Input**: Design documents from `easy-technician-access/specs/003-eta-unified-platform-completion/`

**Organization**: Tasks are grouped by implementation phase and user story to enable independent implementation and testing.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3, US4, US5)
- Include exact file paths in descriptions

---

## Phase 1: Authentication & Session Security (Priority: P1)

**Purpose**: Secure unified authentication using Next.js Route Handlers, HttpOnly cookies, and middleware role protection.

- [ ] T001 [US1] Create Next.js login Route Handler in `easy-technician-access/src/app/api/auth/login/route.ts` to proxy requests to backend and set HttpOnly secure session cookie
- [ ] T002 [US1] Create Next.js register Route Handler in `easy-technician-access/src/app/api/auth/register/route.ts`
- [ ] T003 [US1] Create Next.js logout Route Handler in `easy-technician-access/src/app/api/auth/logout/route.ts` to clear HttpOnly session cookies
- [ ] T004 [US1] Create Next.js session retrieval/refresh Route Handler in `easy-technician-access/src/app/api/auth/session/route.ts`
- [ ] T005 [US1] Update Next.js middleware in `easy-technician-access/src/middleware.ts` to inspect HttpOnly session cookie, decode role claims, and enforce route protection for `/customer/*`, `/technician/*`, and `/admin/*`
- [ ] T006 [P] [US1] Refactor `easy-technician-access/src/lib/auth.ts` and `easy-technician-access/src/lib/api-client.ts` to remove direct `localStorage` token exposure and communicate with Auth Route Handlers
- [ ] T007 [US1] Add unit tests for auth utilities and Route Handlers in `easy-technician-access/src/__tests__/auth.test.ts`

---

## Phase 2: Customer Portal Completion (Priority: P1)

**Purpose**: Complete customer workflows including service catalog, booking creation, status tracking, payments, and reviews.

- [ ] T008 [P] [US2] Enhance service catalog and service detail pages in `easy-technician-access/src/app/customer/catalog/page.tsx` with real API integration and error handling
- [ ] T009 [P] [US2] Complete customer profile and address management in `easy-technician-access/src/app/customer/profile/page.tsx` (or dashboard extension)
- [ ] T010 [US2] Complete booking creation workflow with Zod validation in `easy-technician-access/src/app/customer/bookings/new/page.tsx`
- [ ] T011 [P] [US2] Implement booking list, details, and cancellation views in `easy-technician-access/src/app/customer/bookings/page.tsx`
- [ ] T012 [P] [US2] Complete payment history and transaction status view in `easy-technician-access/src/app/customer/payments/page.tsx`
- [ ] T013 [P] [US2] Add customer review submission component and API integration
- [ ] T014 [US2] Add loading skeletons and error state banners (`ErrorBanner.tsx`) across all customer portal views

---

## Phase 3: Technician Portal Completion (Priority: P2)

**Purpose**: Complete technician job management workflows (profile, skills, availability, job assignment, status progression, wallet).

- [ ] T015 [P] [US3] Complete technician profile, skills, and availability toggle in `easy-technician-access/src/app/technician/profile/page.tsx`
- [ ] T016 [US3] Complete assigned jobs list and incoming request queue in `easy-technician-access/src/app/technician/jobs/page.tsx`
- [ ] T017 [US3] Implement job acceptance and status transition actions (`ACCEPTED`, `IN_PROGRESS`, `COMPLETED`) via `JobStatusActions.tsx`
- [ ] T018 [P] [US3] Complete job history view in `easy-technician-access/src/app/technician/jobs/history/page.tsx`
- [ ] T019 [P] [US3] Complete wallet and earnings history in `easy-technician-access/src/app/technician/wallet/page.tsx`
- [ ] T020 [US3] Add loading skeletons and error boundaries for technician portal pages

---

## Phase 4: Admin Portal Development (Priority: P2)

**Purpose**: Build unified admin layout and role-protected routes (`/admin/*`) mapped against existing backend microservices and API gaps.

- [ ] T021 [US4] Create unified admin layout and sidebar navigation in `easy-technician-access/src/app/admin/layout.tsx`
- [ ] T022 [US4] Implement admin platform analytics dashboard in `easy-technician-access/src/app/admin/dashboard/page.tsx` (incorporating API gap handling)
- [ ] T023 [P] [US4] Implement customer management view in `easy-technician-access/src/app/admin/customers/page.tsx` connected to `user-service`
- [ ] T024 [P] [US4] Implement technician management and verification view in `easy-technician-access/src/app/admin/technicians/page.tsx`
- [ ] T025 [P] [US4] Implement global booking oversight view in `easy-technician-access/src/app/admin/bookings/page.tsx` connected to `booking-service`
- [ ] T026 [P] [US4] Implement payment monitoring view in `easy-technician-access/src/app/admin/payments/page.tsx` connected to `payment-service`
- [ ] T027 [P] [US4] Implement wallet and payout oversight view in `easy-technician-access/src/app/admin/wallets/page.tsx` connected to `wallet-service`
- [ ] T028 [US4] Implement admin announcement broadcast manager in `easy-technician-access/src/app/admin/announcements/page.tsx` connected to `notification-service` (`/api/v1/admin/announcements`)
- [ ] T029 [US4] Add unit tests for admin authorization and component rendering

---

## Phase 5: NFRs, Integration Testing & Production Readiness (Priority: P3)

**Purpose**: Implement loading skeletons, error boundaries, WCAG 2.2 AA accessibility, responsive design, and production build validation.

- [ ] T030 [P] [US5] Implement reusable skeleton loader components in `easy-technician-access/src/components/common/SkeletonLoader.tsx`
- [ ] T031 [P] [US5] Implement React Error Boundaries across portal layouts for graceful error recovery
- [ ] T032 [US5] Audit and refine accessibility (WCAG 2.2 AA) with keyboard navigation, focus indicators, and ARIA labels across all forms and modals
- [ ] T033 [US5] Add automated validation and workflow tests in `easy-technician-access/src/__tests__/`
- [ ] T034 [US5] Validate production build, TypeScript type checking, and Jest test execution (`npm exec tsc --noEmit && npm test && npm run build`)
