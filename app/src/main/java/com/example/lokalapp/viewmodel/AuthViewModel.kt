package com.example.lokalapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lokalapp.analytics.AnalyticsLogger
import com.example.lokalapp.data.OtpManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel(
    private val otpManager: OtpManager,
    private val analyticsLogger: AnalyticsLogger
) : ViewModel() {

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    fun sendOtp(email: String) {
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.update { it.copy(error = "Invalid email format") }
            return
        }

        val otp = otpManager.generateOtp(email)
        analyticsLogger.logOtpGenerated(email)
        _uiState.update { 
            it.copy(
                authState = AuthState.OtpSent(email, otp),
                otpRemainingSeconds = 60,
                cooldownRemainingSeconds = 0,
                error = null
            ) 
        }
        startOtpTimer(email)
    }

    private fun startOtpTimer(email: String) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                val remaining = otpManager.getRemainingTime(email)
                _uiState.update { it.copy(otpRemainingSeconds = (remaining / 1000).toInt()) }
                if (remaining <= 0) break
                delay(1000)
            }
        }
    }

    fun verifyOtp(email: String, otp: String) {
        val result = otpManager.validateOtp(email, otp)
        when (result) {
            is OtpManager.ValidationResult.Success -> {
                analyticsLogger.logOtpValidationSuccess(email)
                _uiState.update { 
                    it.copy(
                        authState = AuthState.Authenticated(email, System.currentTimeMillis()),
                        error = null
                    ) 
                }
                timerJob?.cancel()
            }
            is OtpManager.ValidationResult.Expired -> {
                analyticsLogger.logOtpValidationFailure(email, "Expired")
                _uiState.update { it.copy(error = "OTP Expired. Please resend.") }
            }
            is OtpManager.ValidationResult.Incorrect -> {
                analyticsLogger.logOtpValidationFailure(email, "Incorrect")
                _uiState.update { it.copy(error = "Incorrect OTP. ${result.attemptsLeft} attempts left.") }
            }
            is OtpManager.ValidationResult.MaxAttemptsReached -> {
                analyticsLogger.logOtpValidationFailure(email, "Max attempts")
                _uiState.update { 
                    it.copy(
                        error = "Max attempts reached. Wait 30s.",
                        cooldownRemainingSeconds = (result.cooldownMillis / 1000).toInt()
                    ) 
                }
                startCooldownTimer(result.cooldownMillis)
            }
            is OtpManager.ValidationResult.Cooldown -> {
                _uiState.update { it.copy(error = "Please wait for cooldown.") }
            }
            is OtpManager.ValidationResult.Invalid -> {
                _uiState.update { it.copy(error = "Invalid request.") }
            }
        }
    }

    private fun startCooldownTimer(millis: Long) {
        viewModelScope.launch {
            var remaining = millis
            while (remaining > 0) {
                _uiState.update { it.copy(cooldownRemainingSeconds = (remaining / 1000).toInt()) }
                delay(1000)
                remaining -= 1000
            }
            _uiState.update { it.copy(cooldownRemainingSeconds = 0) }
        }
    }

    fun logout() {
        val currentState = _uiState.value.authState
        if (currentState is AuthState.Authenticated) {
            analyticsLogger.logLogout(currentState.email)
        }
        _uiState.update { it.copy(authState = AuthState.Idle, error = null) }
        timerJob?.cancel()
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
