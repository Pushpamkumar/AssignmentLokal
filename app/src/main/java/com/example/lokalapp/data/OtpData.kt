package com.example.lokalapp.data

data class OtpData(
    val email: String,
    val otp: String,
    val expiryTimestamp: Long,
    val attempts: Int = 0,
    val cooldownUntil: Long = 0
)
