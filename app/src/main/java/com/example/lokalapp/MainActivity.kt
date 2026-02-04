package com.example.lokalapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel

import com.example.lokalapp.analytics.FirebaseAnalyticsLogger
import com.example.lokalapp.data.OtpManager
import com.example.lokalapp.ui.LoginScreen
import com.example.lokalapp.ui.OtpScreen
import com.example.lokalapp.ui.SessionScreen
import com.example.lokalapp.viewmodel.AuthState
import com.example.lokalapp.viewmodel.AuthViewModel

import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics


class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ✅ Initialize Firebase
        FirebaseApp.initializeApp(this)

        // ✅ Get Analytics instance
        val analytics = FirebaseAnalytics.getInstance(this)

        // ✅ Log test event (Activity start)
        val bundle = Bundle()
        bundle.putString("status", "app_started")

        analytics.logEvent("firebase_test", bundle)

        val otpManager = OtpManager()
        val analyticsLogger = FirebaseAnalyticsLogger(this)

        setContent {

            // ✅ Log event when Compose UI loads
            LaunchedEffect(Unit) {
                analytics.logEvent("compose_loaded", null)
            }

            val authViewModel: AuthViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        return AuthViewModel(
                            otpManager,
                            analyticsLogger
                        ) as T
                    }
                }
            )

            val uiState by authViewModel.uiState.collectAsState()

            MaterialTheme {

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {

                    when (val state = uiState.authState) {

                        is AuthState.Idle -> {
                            LoginScreen(
                                onSendOtp = {
                                    authViewModel.sendOtp(it)
                                },
                                error = uiState.error,
                                onClearError = {
                                    authViewModel.clearError()
                                }
                            )
                        }

                        is AuthState.OtpSent -> {
                            OtpScreen(
                                email = state.email,
                                otpDebug = state.otp,
                                remainingSeconds = uiState.otpRemainingSeconds,
                                cooldownSeconds = uiState.cooldownRemainingSeconds,
                                onVerify = {
                                    authViewModel.verifyOtp(
                                        state.email,
                                        it
                                    )
                                },
                                onResend = {
                                    authViewModel.sendOtp(state.email)
                                },
                                error = uiState.error,
                                onClearError = {
                                    authViewModel.clearError()
                                }
                            )
                        }

                        is AuthState.Authenticated -> {
                            SessionScreen(
                                email = state.email,
                                startTime = state.sessionStartTime,
                                onLogout = {
                                    authViewModel.logout()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
