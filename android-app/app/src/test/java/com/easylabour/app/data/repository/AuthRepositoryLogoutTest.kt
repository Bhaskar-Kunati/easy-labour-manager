package com.easylabour.app.data.repository

import com.easylabour.app.data.api.NotificationApiService
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for FCM token deregistration during logout.
 * Both CUSTOMER and LABOUR roles use the same AuthRepository.logout() path.
 */
class AuthRepositoryLogoutTest {

    private lateinit var sessionManager: SessionManager
    private lateinit var notificationApiService: NotificationApiService
    private lateinit var repository: AuthRepository

    @Before
    fun setUp() {
        sessionManager = mockk(relaxed = true)
        notificationApiService = mockk(relaxed = true)
        // AuthService is not used in logout; pass a relaxed mock
        val authService = mockk<com.easylabour.app.data.api.AuthService>(relaxed = true)
        repository = AuthRepository(authService, sessionManager, notificationApiService)
    }

    // ── Successful deregistration ─────────────────────────────────────────────

    @Test
    fun `logout deregisters FCM token then clears session - CUSTOMER role`() = runTest {
        every { sessionManager.fcmToken } returns "fcm-customer-token"
        coEvery { notificationApiService.deleteToken("fcm-customer-token") } just Runs

        repository.logout()

        coVerify(exactly = 1) { notificationApiService.deleteToken("fcm-customer-token") }
        verify(exactly = 1) { sessionManager.logout() }
    }

    @Test
    fun `logout deregisters FCM token then clears session - LABOUR role`() = runTest {
        every { sessionManager.fcmToken } returns "fcm-labour-token"
        coEvery { notificationApiService.deleteToken("fcm-labour-token") } just Runs

        repository.logout()

        coVerify(exactly = 1) { notificationApiService.deleteToken("fcm-labour-token") }
        verify(exactly = 1) { sessionManager.logout() }
    }

    // ── Missing FCM token ─────────────────────────────────────────────────────

    @Test
    fun `logout skips deregistration when FCM token is null`() = runTest {
        every { sessionManager.fcmToken } returns null

        repository.logout()

        coVerify(exactly = 0) { notificationApiService.deleteToken(any()) }
        verify(exactly = 1) { sessionManager.logout() }
    }

    @Test
    fun `logout skips deregistration when FCM token is blank`() = runTest {
        every { sessionManager.fcmToken } returns "   "

        repository.logout()

        coVerify(exactly = 0) { notificationApiService.deleteToken(any()) }
        verify(exactly = 1) { sessionManager.logout() }
    }

    // ── Network failure – session still cleared ───────────────────────────────

    @Test
    fun `logout clears session even when deregistration throws network exception`() = runTest {
        every { sessionManager.fcmToken } returns "fcm-token-xyz"
        coEvery { notificationApiService.deleteToken("fcm-token-xyz") } throws
            java.io.IOException("No network")

        // Must not throw
        repository.logout()

        coVerify(exactly = 1) { notificationApiService.deleteToken("fcm-token-xyz") }
        verify(exactly = 1) { sessionManager.logout() }
    }

    @Test
    fun `logout clears session even when deregistration returns HTTP 401`() = runTest {
        every { sessionManager.fcmToken } returns "fcm-expired-token"
        coEvery { notificationApiService.deleteToken("fcm-expired-token") } throws
            retrofit2.HttpException(
                okhttp3.ResponseBody.create(null, "").let {
                    retrofit2.Response.error<Any>(401, it)
                }
            )

        repository.logout()

        coVerify(exactly = 1) { notificationApiService.deleteToken("fcm-expired-token") }
        verify(exactly = 1) { sessionManager.logout() }
    }

    // ── Session credentials cleared ───────────────────────────────────────────

    @Test
    fun `logout always clears session credentials`() = runTest {
        every { sessionManager.fcmToken } returns null

        repository.logout()

        verify(exactly = 1) { sessionManager.logout() }
    }

    // ── Duplicate logout guard ────────────────────────────────────────────────
    // The duplicate-call guard lives in AuthViewModel (LoggingOut state check).
    // AuthRepository.logout() itself is idempotent: calling it twice just clears
    // the session twice, which is harmless. This test documents that behaviour.

    @Test
    fun `logout is safe to call twice - clears session both times`() = runTest {
        every { sessionManager.fcmToken } returns null

        repository.logout()
        repository.logout()

        verify(exactly = 2) { sessionManager.logout() }
    }
}
