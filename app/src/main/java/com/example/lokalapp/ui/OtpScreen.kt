package com.example.lokalapp.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun OtpScreen(
    email: String,
    otpDebug: String,
    remainingSeconds: Int,
    cooldownSeconds: Int,
    onVerify: (String) -> Unit,
    onResend: () -> Unit,
    error: String?,
    onClearError: () -> Unit
) {
    var otpInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "Enter OTP sent to $email", style = MaterialTheme.typography.bodyLarge)
        Text(text = "(Debug OTP: $otpDebug)", style = MaterialTheme.typography.bodySmall)
        Spacer(modifier = Modifier.height(16.dp))
        TextField(
            value = otpInput,
            onValueChange = { if (it.length <= 6) otpInput = it },
            label = { Text("6-digit OTP") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = "Expires in: $remainingSeconds s")
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = { onVerify(otpInput) },
            modifier = Modifier.fillMaxWidth(),
            enabled = cooldownSeconds == 0 && otpInput.length == 6
        ) {
            Text("Verify OTP")
        }
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(
            onClick = onResend,
            enabled = cooldownSeconds == 0
        ) {
            Text(if (cooldownSeconds > 0) "Resend in $cooldownSeconds s" else "Resend OTP")
        }

        if (error != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = error, color = MaterialTheme.colorScheme.error)
            Button(onClick = onClearError) {
                Text("Dismiss")
            }
        }
    }
}
