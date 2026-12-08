# Tasks: FCM End-to-End Integration & Notification Delivery Hardening (Feature 018)

**Input**: Design documents from `backend-microservices/notification-service/specs/018-fcm-e2e-integration/`

**Organization**: Tasks are grouped by user story and hardening phase to validate the complete notification workflow.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3, US4, US5)

---

## Phase 1: User Story 1 - End-to-End FCM Token Lifecycle & Logout Deregistration (Priority: P1)

- [x] T001 [US1] Verify secure FCM token persistence in `android-app/app/src/main/java/com/easylabour/app/data/repository/SessionManager.kt`
- [x] T002 [US1] Implement FCM token refresh handling in `android-app/app/src/main/java/com/easylabour/app/service/MyFirebaseMessagingService.kt`
- [x] T003 [US1] Implement reliable logout token deregistration in `android-app/app/src/main/java/com/easylabour/app/data/repository/Repositories.kt` (AuthRepository)
- [x] T004 [US1] Prevent duplicate logout requests and expose states in `android-app/app/src/main/java/com/easylabour/app/viewmodel/AuthViewModel.kt`

## Phase 2: User Story 2 & 3 - Event-Driven Delivery, Tap Navigation & Inbox (Priority: P1/P2)

- [x] T005 [P] [US2] Verify Kafka event listeners for booking, payment, and tracking in `backend-microservices/notification-service/`
- [x] T006 [P] [US3] Verify notification tap deep-link navigation in `android-app/app/src/main/java/com/easylabour/app/ui/navigation/AppNavigation.kt`
- [x] T007 [P] [US3] Verify notification inbox UI and unread badge synchronization in `android-app/app/src/main/java/com/easylabour/app/ui/screens/NotificationInboxScreen.kt`

## Phase 3: User Story 4 - Admin Announcement Authorization & Targeting (Priority: P3)

- [x] T008 [P] [US4] Verify admin announcement controller and `ROLE_ADMIN` security restrictions in `backend-microservices/notification-service/`
- [x] T009 [US4] Test targeted announcement delivery to customer and worker segments

## Phase 4: User Story 5 - Production Firebase Configuration & Smoke Testing (Priority: P3)

- [x] T010 [P] [US5] Verify production Firebase credentials configuration (`firebase.credentials.path`) and local mock fallback
- [x] T011 [US5] Execute Android unit tests (`AuthRepositoryLogoutTest`, `AuthViewModelLogoutTest`)
- [x] T012 [US5] Document physical-device smoke test checklist and verification results
