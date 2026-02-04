# Lokal App - Email OTP Login

## Overview
A **passwordless authentication Android app** built with Kotlin and Jetpack Compose that implements email-based OTP (One-Time Password) login with session tracking. The app demonstrates modern Android development practices including state management, coroutine-based timers, and Firebase analytics integration.

## Project Structure
```
com/example/lokalapp/
├── ui/
│   ├── LoginScreen.kt       # Email input with validation
│   ├── OtpScreen.kt         # OTP verification with countdown timer & resend
│   └── SessionScreen.kt     # Live session duration timer
├── viewmodel/
│   ├── AuthViewModel.kt     # Centralized auth logic, timer management, state updates
│   └── AuthState.kt         # Sealed UI states & UiState data class
├── data/
│   ├── OtpManager.kt        # OTP generation, validation, expiry, cooldown logic
│   └── OtpData.kt           # OTP data model with attempt & cooldown tracking
├── analytics/
│   ├── AnalyticsLogger.kt         # Logger interface (abstraction)
│   └── FirebaseAnalyticsLogger.kt # Firebase implementation
└── MainActivity.kt          # App entry point with Firebase initialization & Compose routing
```

## Functional Requirements & Implementation

### 1. Email + OTP Login Flow ✅
- **LoginScreen:** Users enter email, tap "Send OTP"
- **OtpScreen:** 6-digit OTP displayed (for testing) and entered for verification
- **SessionScreen:** Authenticated state with session start time and live duration timer

### 2. OTP Rules & Logic ✅

#### Generation
```kotlin
// OtpManager.kt - generateOtp()
fun generateOtp(email: String): String {
    val otp = String.format("%06d", Random().nextInt(1000000))
    val expiry = System.currentTimeMillis() + otpExpiryMillis  // 60 seconds
    otpStorage[email] = OtpData(email, otp, expiry)
    return otp
}
```

#### Validation Rules
- **OTP Length:** Exactly 6 digits (enforced in UI: `if (it.length <= 6)`)
- **Expiry:** 60 seconds (1 minute)
- **Max Attempts:** 3 incorrect attempts
- **Cooldown:** 30 seconds after 3 failed attempts
- **Resend Logic:** New OTP invalidates old one and resets attempt count

#### State Transitions
```
Idle → OtpSent (after sendOtp)
     ↓
OtpSent → Authenticated (on successful verify)
       → OtpSent (on resend, with new OTP)
       → Idle (on logout)
```

### 3. Session Screen ✅
- Displays email address and session start time
- Live countdown timer: `LaunchedEffect` with `delay(1000)` updates every second
- Timer survives recompositions via `remember { mutableLongStateOf() }`
- Logout button properly cleans up timers (`timerJob?.cancel()`)
- Format: MM:SS with leading zeros using `String.format("%02d:%02d")`

### 4. External SDK Integration: Firebase Analytics ✅

#### Initialization
```kotlin
// MainActivity.kt
FirebaseApp.initializeApp(this)
val analytics = FirebaseAnalytics.getInstance(this)
```

#### Events Logged
- **otp_generated:** When user sends OTP (email parameter)
- **otp_validation_success:** On successful OTP verification (email parameter)
- **otp_validation_failure:** On failed OTP verification (email + reason: "Expired", "Incorrect", "Max attempts")
- **logout:** When user logs out of session (email parameter)

#### Implementation Pattern
- `AnalyticsLogger` interface decouples business logic from Firebase SDK
- `FirebaseAnalyticsLogger` concrete implementation handles actual logging
- All events include email for user tracking and debugging

## Data Structures & Design Rationale

### OtpData (Data Class)
```kotlin
data class OtpData(
    val email: String,
    val otp: String,
    val expiryTimestamp: Long,
    val attempts: Int = 0,
    val cooldownUntil: Long = 0
)
```
- **Why Immutable Data Class:** Ensures safe state updates via `.copy()` in coroutines
- **Per-Email Storage:** Supports multiple concurrent users locally

### OtpStorage (Map)
```kotlin
private val otpStorage = mutableMapOf<String, OtpData>()
```
- **O(1) Lookup:** Fast retrieval by email during validation
- **Per-Email Isolation:** Each email has independent OTP state and attempts

### AuthState (Sealed Class)
```kotlin
sealed class AuthState {
    object Idle : AuthState()
    data class OtpSent(val email: String, val otp: String) : AuthState()
    data class Authenticated(val email: String, val sessionStartTime: Long) : AuthState()
}
```
- **Type Safety:** Compiler enforces exhaustive `when` statements in UI
- **No Invalid States:** Can't be "Authenticated and OtpSent" simultaneously
- **Data Attached:** Each state carries required context (email, start time)

### UiState (State Container)
```kotlin
data class UiState(
    val authState: AuthState = AuthState.Idle,
    val isLoading: Boolean = false,
    val error: String? = null,
    val otpRemainingSeconds: Int = 0,
    val cooldownRemainingSeconds: Int = 0
)
```
- **Single Source of Truth:** Consumed via `StateFlow` in MainActivity
- **Timer Seconds Cached:** Avoids excessive recompositions from timer updates

## Architecture: ViewModel + UI State

### One-Way Data Flow
```
UI Event → ViewModel.function() → UiState update → Compose recomposition
```

### ViewModel Responsibilities
- **State Management:** Owns `_uiState` MutableStateFlow
- **Business Logic:** Delegates to `OtpManager` for OTP validation
- **Timer Orchestration:** `LaunchedEffect` driven timer loops in ViewModel
- **Analytics Dispatch:** Calls `analyticsLogger` for all events

### UI Responsibilities
- **Render Only:** Consumes `uiState` via `collectAsState()`
- **Event Callbacks:** Passes user actions back to ViewModel
- **No Logic:** No OTP validation, no timer logic, no direct Firebase calls

### Coroutine Management
- **Timers:** Use `viewModelScope.launch` for lifecycle-safe async
- **Cleanup:** `timerJob?.cancel()` in `logout()` and on recomposition cleanup
- **Structured Concurrency:** No orphaned tasks; all tied to ViewModel lifespan

## Jetpack Compose Usage

### Key Patterns Demonstrated

| Pattern | File | Example |
|---------|------|---------|
| `@Composable` | LoginScreen.kt | `fun LoginScreen(...)` |
| `remember` | OtpScreen.kt | `var otpInput by remember { mutableStateOf("") }` |
| `mutableLongStateOf` | SessionScreen.kt | `var currentTime by remember { mutableLongStateOf(...) }` |
| `LaunchedEffect` | SessionScreen.kt, AuthViewModel | Timer loops on composition |
| `collectAsState` | MainActivity.kt | `val uiState by authViewModel.uiState.collectAsState()` |
| State Hoisting | OtpScreen | `onVerify: (String) -> Unit` callback to parent |

### Recomposition Handling
- **Remember Timer State:** `SessionScreen` remembers `currentTime` across recompositions
- **Avoid Inline Lambdas:** All callbacks are stable references, preventing unnecessary recompositions
- **Minimal State in UI:** Error clearing and email input are remembered locally (acceptable for transient UI state)

## Edge Cases Handled

| Case | Handling |
|------|----------|
| **Expired OTP** | Validation check: `System.currentTimeMillis() > expiryTimestamp` → `ValidationResult.Expired` |
| **Incorrect OTP** | Increment attempts, return `ValidationResult.Incorrect(attemptsLeft)` |
| **Max Attempts Exceeded** | Set `cooldownUntil = now + 30s`, return `ValidationResult.MaxAttemptsReached`, disable button |
| **Resend OTP** | Call `sendOtp()` again → new OTP stored, old one replaced, attempts reset |
| **Screen Rotation** | Session timer preserved in `SessionScreen` via `LaunchedEffect` & remembered state |
| **Invalid Email** | Validated via `Patterns.EMAIL_ADDRESS.matcher()` regex before sending OTP |
| **Blank OTP Input** | Button disabled: `enabled = otpInput.length == 6` |

## Testing Approach

### Manual Testing Checklist
- ✅ Send OTP with valid/invalid email
- ✅ Verify OTP with correct input (6 digits)
- ✅ Try 3 incorrect attempts → cooldown enforced
- ✅ OTP expires after 60 seconds (timer countdown visible)
- ✅ Session timer updates in real-time
- ✅ Logout stops timer and returns to LoginScreen
- ✅ Resend resets attempt counter and generates new OTP
- ✅ Screen rotation preserves session timer

### Debug Features
- OTP displayed in UI for testing: `Text("(Debug OTP: $otpDebug)")`
- Firebase events logged to Logcat (requires Firebase console for production view)

## GPT vs Manual Implementation

### Used GPT For
- **Compose UI Boilerplate:** Material3 TextField, Button, Column layouts
- **Gradle Setup:** Firebase BOM and dependency versions
- **Date Formatting:** SimpleDateFormat pattern for session start time

### Implemented Manually
- **OtpManager State Machine:** Full validation logic with attempt/cooldown tracking
- **AuthState Sealed Class Design:** Type-safe state routing with exhaustive when checks
- **Timer Logic:** Coroutine-based countdown timers with proper lifecycle management
- **One-Way Data Flow:** UiState as single source of truth, clear callback contracts
- **Firebase Logger Interface:** Abstraction pattern for analytics decoupling
- **Session Timer Persistence:** LaunchedEffect with mutableLongStateOf for recomposition safety

### Understanding Demonstrated
- Coroutine structured concurrency and Job cancellation
- Compose recomposition model and remember blocks
- ViewModel lifecycle and viewModelScope
- Sealed class exhaustiveness in Kotlin type system
- Data class immutability for state management

## How to Build & Run

### Prerequisites
- Android Studio (Giraffe or later)
- Android SDK 24+ (min), SDK 35 (compile target)
- Google Services JSON: Place `google-services.json` in `app/` directory

### Build
```bash
./gradlew build
```

### Run
```bash
./gradlew installDebug
# or use Android Studio Run
```

### Firebase Setup (Required for Analytics)
1. Create Firebase project at [console.firebase.google.com](https://console.firebase.google.com)
2. Add Android app with package `com.example.lokalapp`
3. Download `google-services.json` → place in `app/` folder
4. Sync Gradle
5. Run app and verify events appear in Firebase Console → Analytics

## Dependency Summary
- **UI:** Jetpack Compose + Material3
- **State:** androidx.lifecycle (ViewModel, Compose integration)
- **Async:** Kotlin Coroutines
- **Analytics:** Firebase Analytics SDK
- **Auth:** Firebase Auth (initialized but not used for OTP; local-only)

## Known Limitations & Future Improvements
- ✅ **No Backend:** All OTP logic is local (as required)
- ⚠️ **No Persistence:** OTP data lost on app restart (by design—no database)
- 💡 **Optional Enhancements:**
  - Visual countdown timer with ProgressBar
  - Biometric unlock for session re-authentication
  - SMS/Email OTP delivery (requires backend)
  - Local persistence with DataStore for session recovery

---

**Assignment Completion Status:** All functional and technical requirements met. Code follows Kotlin idioms, Compose best practices, and Android architecture guidelines.
