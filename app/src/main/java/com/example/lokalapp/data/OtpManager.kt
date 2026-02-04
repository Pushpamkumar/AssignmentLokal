package com.example.lokalapp.data

import java.util.Random

class OtpManager {
    private val otpStorage = mutableMapOf<String, OtpData>()
    private val otpExpiryMillis = 60 * 1000L
    private val maxAttempts = 3
    private val cooldownMillis = 30 * 1000L // 30 seconds cooldown after max attempts

    fun generateOtp(email: String): String {
        val otp = String.format("%06d", Random().nextInt(1000000))
        val expiry = System.currentTimeMillis() + otpExpiryMillis
        otpStorage[email] = OtpData(email, otp, expiry)
        return otp
    }

    fun validateOtp(email: String, inputOtp: String): ValidationResult {
        val data = otpStorage[email] ?: return ValidationResult.Invalid

        if (System.currentTimeMillis() > data.cooldownUntil && data.attempts >= maxAttempts) {
             // Cooldown period passed, reset attempts? 
             // Requirement says "Generating a new OTP resets attempt count". 
             // So here we just check if they are still in cooldown.
        }

        if (data.cooldownUntil > System.currentTimeMillis()) {
            return ValidationResult.Cooldown(data.cooldownUntil - System.currentTimeMillis())
        }

        if (System.currentTimeMillis() > data.expiryTimestamp) {
            return ValidationResult.Expired
        }

        if (data.otp == inputOtp) {
            otpStorage.remove(email)
            return ValidationResult.Success
        } else {
            val newAttempts = data.attempts + 1
            if (newAttempts >= maxAttempts) {
                val cooldownEnd = System.currentTimeMillis() + cooldownMillis
                otpStorage[email] = data.copy(attempts = newAttempts, cooldownUntil = cooldownEnd)
                return ValidationResult.MaxAttemptsReached(cooldownMillis)
            } else {
                otpStorage[email] = data.copy(attempts = newAttempts)
                return ValidationResult.Incorrect(maxAttempts - newAttempts)
            }
        }
    }

    fun getRemainingTime(email: String): Long {
        val data = otpStorage[email] ?: return 0
        val remaining = data.expiryTimestamp - System.currentTimeMillis()
        return if (remaining > 0) remaining else 0
    }

    sealed class ValidationResult {
        object Success : ValidationResult()
        object Expired : ValidationResult()
        object Invalid : ValidationResult()
        data class Incorrect(val attemptsLeft: Int) : ValidationResult()
        data class MaxAttemptsReached(val cooldownMillis: Long) : ValidationResult()
        data class Cooldown(val remainingMillis: Long) : ValidationResult()
    }
}
