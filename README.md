# Lokal App - Email OTP Login

## Project Structure
```
ui/
├── LoginScreen.kt       # Email input and validation
├── OtpScreen.kt         # OTP entry with timer and resend logic
├── SessionScreen.kt     # Authenticated state with live session timer

viewmodel/
├── AuthViewModel.kt     # Business logic, timer management, state updates
├── AuthState.kt         # Sealed class for UI states (Idle, OtpSent, Authenticated, Error)

data/
├── OtpManager.kt        # Local OTP generation, validation, and expiry logic
├── OtpData.kt           # Data model for stored OTPs

analytics/
├── AnalyticsLogger.kt         # Abstract logger interface
├── FirebaseAnalyticsLogger.kt # Concrete Firebase implementation
```

## OTP Logic and Expiry
- **Generation:** Uses `java.util.Random` to create a 6-digit string.
- **Storage:** Stored in a `mutableMapOf<String, OtpData>()` where the key is the user's email.
- **Expiry:** `expiryTimestamp` is calculated as `System.currentTimeMillis() + 60,000`.
- **Validation:** 
  - Checks if OTP exists for email.
  - Checks if system time > expiry.
  - Checks attempt count (max 3).
  - If 3 incorrect attempts occur, a **30-second cooldown** is enforced.
- **Resend:** Generating a new OTP replaces the old one and resets attempts.

## Data Structures
- **Map<String, OtpData>:** Chosen for O(1) lookup of OTP state by email. This allows handling multiple users (though locally simulated).
- **Sealed Classes (AuthState):** Ensures type-safe state handling in the UI, preventing invalid transitions and making state management predictable.

## Firebase Analytics
- **Chosen Because:** It is the industry standard for Android app analytics, providing robust event tracking and user behavior insights out of the box.
- **Implementation:** Wrapped in an interface (`AnalyticsLogger`) to decouple the business logic from the specific SDK, facilitating easier testing and future migrations.

## GPT Usage vs Manual Implementation
- **GPT:** Used for generating boilerplate Compose UI code and setting up the Gradle project structure quickly.
- **Manual:** 
  - Implementation of the `OtpManager` logic (state machine for validation, expiry, and cooldown).
  - Designing the `AuthState` sealed class and `UiState` flow.
  - Coroutine-based timer logic in `AuthViewModel` and `SessionScreen`.
  - Ensuring strict adherence to "no global state" and "one-way data flow" requirements.

## How to Run
1. Open the project in Android Studio.
2. Ensure you have a `google-services.json` in the `app/` directory (A placeholder might be needed if not provided, but the code is ready for it). *Note: Since this is a task, I have added the dependency but a real Firebase project requires the JSON file.*
3. Sync Gradle and Run on an emulator or device.
