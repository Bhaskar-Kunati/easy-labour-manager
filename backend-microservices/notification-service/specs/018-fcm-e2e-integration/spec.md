# Feature Specification: FCM End-to-End Integration & Notification Delivery Hardening (Feature 018)

**Feature Branch**: `018-fcm-e2e-integration`

**Created**: November 28, 2026

**Status**: Draft

**Input**: User description: "Validate and harden the complete EasyTechnician push notification workflow across Android, backend microservices, Firebase Cloud Messaging (FCM), and admin announcements. Feature 017 (Push Notification & In-App Messaging) is already implemented. Do not recreate its functionality."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - End-to-End FCM Token Lifecycle & Logout Deregistration (Priority: P1)
As a mobile app user (Customer or Labour), I want my FCM device token to be securely persisted upon app initialization, registered upon successful login, and explicitly deregistered from the backend when logging out, so that push notifications never leak to unauthorized or signed-out users.

**Why this priority**: Essential for session security and correct device targeting in push delivery.

**Independent Test**: Log in as a customer or labour user, verify token registration with `notification-service`, initiate logout, verify that the backend token deregistration endpoint is called, and ensure local credentials and FCM token state are cleared.

**Acceptance Scenarios**:
1. **Given** a user is logged in, **When** `FirebaseMessagingService.onNewToken()` or app launch occurs, **Then** the FCM token is successfully registered with `notification-service` (`POST /api/v1/notifications/tokens`).
2. **Given** an authenticated user initiates logout, **When** logout executes, **Then** the backend token deletion endpoint (`DELETE /api/v1/notifications/tokens/{token}`) is called, and local session credentials are cleaned up even if the network request fails or times out.
3. **Given** both CUSTOMER and LABOUR roles, **When** either role logs out, **Then** identical token deregistration and session cleanup behavior is enforced.

---

### User Story 2 - End-to-End Event-Driven Notification Delivery (Priority: P1)
As a customer or worker, I want to receive automated push notifications triggered by backend microservice events (booking creation, worker assignment, status updates, payments, and tracking milestones) as well as unread in-app message synchronization, so that I am always updated on service progress.

**Why this priority**: Core operational value proposition of the system.

**Independent Test**: Trigger booking lifecycle events via Kafka topics and verify that `notification-service` consumes them, dispatches FCM pushes, and stores in-app notifications in MongoDB.

**Acceptance Scenarios**:
1. **Given** a customer or worker has an active FCM token, **When** booking, payment, or tracking events are published to Kafka, **Then** `notification-service` processes the event and delivers an FCM push notification.
2. **Given** notifications are received, **When** the user opens the notification inbox in the Android app, **Then** unread counts and message histories are correctly synchronized.

---

### User Story 3 - Notification Tap Navigation & Inbox Synchronization (Priority: P2)
As a mobile app user, I want to tap on a push notification or in-app notification item to navigate directly to the relevant screen (e.g., booking details, tracking, or payments), so that I can take immediate action without manual searching.

**Why this priority**: Streamlines user experience and reduces interaction friction.

**Independent Test**: Send a notification payload with navigation metadata and verify that tapping the notification deep-links to the designated screen.

**Acceptance Scenarios**:
1. **Given** a push notification arrives in foreground or background, **When** the user taps the notification, **Then** the app opens and routes the user to the correct target screen using `AppNavigation`.
2. **Given** an in-app notification is read, **When** the user marks it as read, **Then** the unread badge count updates immediately.

---

### User Story 4 - Admin Announcement Authorization & Targeting (Priority: P3)
As an administrator, I want to publish targeted announcements (for customers, workers, or broadcast) securely, so that only authorized administrative staff can dispatch announcements and users receive relevant updates.

**Why this priority**: Ensures secure administrative broadcasting and user segmentation.

**Independent Test**: Attempt announcement creation as an unauthorized user (expect HTTP 403), then as an admin (expect successful dispatch and delivery to targeted users).

**Acceptance Scenarios**:
1. **Given** a non-admin user, **When** they attempt to create an announcement, **Then** the request is rejected with HTTP 403 Forbidden.
2. **Given** an authenticated admin user, **When** they broadcast a targeted customer or worker announcement, **Then** the notification is stored and pushed to the specified recipient segment.

---

### User Story 5 - Production Firebase Configuration & Smoke Testing (Priority: P3)
As a platform operator, I want to distinguish between mocked local Firebase providers and production Firebase credentials, and execute physical-device smoke tests, so that production push notification delivery is reliable and secure.

**Why this priority**: Guarantees production readiness without leaking credentials.

**Independent Test**: Validate environment configuration and run physical-device smoke-test checklist.

**Acceptance Scenarios**:
1. **Given** production configuration, **When** Firebase credentials are provided via secure environment variables or secret mounts, **Then** `notification-service` connects to real FCM servers.
2. **Given** local development mode, **When** credentials are absent, **Then** FCM interactions fail gracefully or use mock implementations without crashing the service.

---

### Edge Cases
- What happens if the FCM token deregistration network call fails with 401 Unauthorized or IOException during logout? (The exception is caught gracefully, and local session logout still completes successfully).
- What happens when duplicate push events are received? (Idempotency checks or deduplication rules prevent duplicate notifications).
- How are invalid/expired FCM tokens handled? (FCM NotRegistered responses trigger automatic removal from MongoDB device token collections).

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The Android application MUST persist FCM tokens securely in `SessionManager` and register them upon successful login or token refresh.
- **FR-002**: The Android application MUST invoke the backend FCM token deregistration endpoint (`DELETE /api/v1/notifications/tokens/{token}`) prior to clearing local authentication state during logout for both CUSTOMER and LABOUR roles, with a non-blocking timeout/catch fallback.
- **FR-003**: The backend `notification-service` MUST correctly process Kafka events from booking, payment, and tracking services, generating push notifications and MongoDB in-app records.
- **FR-004**: The Android application MUST support deep-link navigation upon tapping push or in-app notifications.
- **FR-005**: The admin module MUST enforce strict RBAC (`ROLE_ADMIN`) on announcement publishing endpoints.
- **FR-006**: The system MUST support robust error handling for network timeouts and invalid FCM tokens.

### Reused vs. New Functionality Analysis
- **Reused Functionality**:
  - Feature 017 push notification infrastructure (`NotificationApiService`, `MyFirebaseMessagingService`, MongoDB token & notification stores).
  - Feature 007 Kafka event listeners and common DTOs.
  - JWT authentication and security filters.
- **New Functionality**:
  - Hardening of logout FCM deregistration flow across all user roles (CUSTOMER and LABOUR).
  - End-to-end integration verification, smoke testing checklists, and production readiness documentation.

### Success Criteria

- **Measurable Outcomes**:
  - 100% of logout attempts successfully clear local session state even if backend token deregistration fails or times out.
  - 100% of valid event-driven Kafka messages result in notification processing within `notification-service`.
  - Zero unauthenticated access to admin announcement endpoints.
  - Successful execution of automated unit/integration tests and physical-device smoke test verification.
