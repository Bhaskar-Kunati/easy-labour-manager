package com.easylabour.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.easylabour.app.data.model.*
import com.easylabour.app.data.repository.AuthRepository
import com.easylabour.app.data.repository.SessionManager
import com.easylabour.app.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: AuthRepository
) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState

    fun sendOtp(mobileNumber: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                repository.sendOtp(mobileNumber)
                _authState.value = AuthState.OtpSent
            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.message ?: "Failed to send OTP")
            }
        }
    }

    fun verifyOtp(mobileNumber: String, otp: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                repository.verifyOtp(mobileNumber, otp)
                _authState.value = AuthState.OtpVerified
            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.message ?: "Invalid OTP")
            }
        }
    }

    fun register(user: UserDto) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                repository.register(user)
                _authState.value = AuthState.OtpSent // Or another appropriate state
            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.message ?: "Registration failed")
            }
        }
    }

    fun login(mobileNumber: String, password: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                val response = repository.login(mobileNumber, password)
                _authState.value = AuthState.Success(response)
            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.message ?: "Login failed")
            }
        }
    }

    /**
     * Attempts to deregister the FCM device token from the backend, then clears local session.
     * Deregistration failure is non-fatal: the session is always cleared.
     * Callers should observe [authState] for [AuthState.LoggedOut] to trigger navigation.
     */
    fun logout() {
        if (_authState.value == AuthState.LoggingOut || _authState.value == AuthState.LoggedOut) return
        _authState.value = AuthState.LoggingOut
        viewModelScope.launch {
            try {
                repository.logout()
            } catch (e: Exception) {
                // Non-fatal, session cleared in repository
            } finally {
                _authState.value = AuthState.LoggedOut
            }
        }
    }
}

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    object OtpSent : AuthState()
    object OtpVerified : AuthState()
    object LoggingOut : AuthState()
    object LoggedOut : AuthState()
    data class Success(val response: AuthResponse) : AuthState()
    data class Error(val message: String) : AuthState()
}
