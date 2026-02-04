package com.example.lokalapp.viewmodel

sealed class AuthState {
    object Idle : AuthState()
    data class OtpSent(val email: String, val otp: String) : AuthState()
    data class Authenticated(val email: String, val sessionStartTime: Long) : AuthState()
}

data class UiState(
    val authState: AuthState = AuthState.Idle,
    val isLoading: Boolean = false,
    val error: String? = null,
    val otpRemainingSeconds: Int = 0,
    val cooldownRemainingSeconds: Int = 0
)
