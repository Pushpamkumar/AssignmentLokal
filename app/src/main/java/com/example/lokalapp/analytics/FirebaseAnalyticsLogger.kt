package com.example.lokalapp.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

class FirebaseAnalyticsLogger(context: Context) : AnalyticsLogger {
    private val firebaseAnalytics = FirebaseAnalytics.getInstance(context)

    override fun logOtpGenerated(email: String) {
        val bundle = Bundle().apply {
            putString("email", email)
        }
        firebaseAnalytics.logEvent("otp_generated", bundle)
    }

    override fun logOtpValidationSuccess(email: String) {
        val bundle = Bundle().apply {
            putString("email", email)
        }
        firebaseAnalytics.logEvent("otp_validation_success", bundle)
    }

    override fun logOtpValidationFailure(email: String, reason: String) {
        val bundle = Bundle().apply {
            putString("email", email)
            putString("reason", reason)
        }
        firebaseAnalytics.logEvent("otp_validation_failure", bundle)
    }

    override fun logLogout(email: String) {
        val bundle = Bundle().apply {
            putString("email", email)
        }
        firebaseAnalytics.logEvent("logout", bundle)
    }
}
