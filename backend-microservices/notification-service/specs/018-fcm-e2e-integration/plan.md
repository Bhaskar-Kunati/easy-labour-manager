# Implementation Plan: FCM End-to-End Integration & Notification Delivery Hardening (Feature 018)

**Feature Branch**: `018-fcm-e2e-integration`
**Spec File**: [spec.md](spec.md)
**Created**: November 28, 2026

## Technical Context

- **Language / Runtime**: Java 19 (Spring Boot 3.2), Kotlin (Android app).
- **Architecture**: Event-driven microservices (`notification-service`), Kafka event consumption, MongoDB for notification storage and device token registry.
- **APIs**: REST endpoints secured with JWT (`common-lib` filter / Spring Security) and internal secret validation (`X-Internal-Service-Key`).
- **Client**: Android Jetpack Compose app with Firebase Messaging SDK integration (`MyFirebaseMessagingService`), `SessionManager`, `AuthRepository`, `AuthViewModel`, and `AppNavigation`.
- **Scope**: Hardening and validation of E2E FCM token lifecycle (login, refresh, logout deregistration for CUSTOMER and LABOUR), event-driven notification dispatch, notification tap navigation, admin announcement RBAC, and physical-device smoke testing.

## Constitution Check

- Compliant with project microservice architecture, Spring Boot conventions, Java 19 best practices, and security mandates (JWT, internal service key auth).
- Reuses existing Feature 017 implementation and Kafka infrastructure without duplicating components.

## Phase 0: Verification & Discovery

1. **Token Lifecycle Audit**: Verify `SessionManager.fcmToken`, `MyFirebaseMessagingService.onNewToken()`, and `AuthRepository.logout()` token deregistration.
2. **Role Verification**: Ensure CUSTOMER and LABOUR roles follow identical secure logout and FCM token deletion paths.
3. **Error Handling & Resilience**: Confirm that backend deregistration or network failures during logout do not block local session termination.

## Phase 1: Hardening & Test Strategy

- **Backend Integration Tests**: Verify device token registration, deletion (handling 401 and network errors), admin announcement authorization (ROLE_ADMIN enforcement), and event-driven Kafka push notification dispatch.
- **Android Unit Tests**: Validate `AuthRepositoryLogoutTest` and `AuthViewModelLogoutTest` covering successful deregistration, backend failure, missing token, HTTP 401, duplicate logout prevention, and local session cleanup.
- **Physical-Device Smoke Test Checklist**: Define manual testing steps for real FCM delivery versus local mocked development mode.
