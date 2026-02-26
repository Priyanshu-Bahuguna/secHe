# secHe 🔒

A lightweight Android app lock that protects any installed app with PIN or biometric authentication. Once a locked app is detected in the foreground, secHe immediately intercepts and shows a lock screen — the app only opens after the correct authentication.

---

## Features

- **PIN setup** on first launch (hashed with PBKDF2 + random salt, stored in `EncryptedSharedPreferences`)
- **Biometric support** (fingerprint / face) via `BiometricPrompt` if the device supports it
- **Add any app** from a searchable list with a toggle switch
- **Foreground monitoring** via a persistent `Foreground Service` + `UsageStatsManager`
- **Auto re-locks** when the user leaves a locked app (home button, recents, or switching apps)
- **Survives reboots** — a `BroadcastReceiver` restarts the service on boot
- **Lock screen can't be bypassed** — back button is blocked, no recents escape

---

## How It Works

```
App opens
   ↓
First launch? → Set PIN → Save as PBKDF2 hash in EncryptedSharedPreferences
   ↓
MainActivity shows locked apps list
   ↓
Tap + → Pick apps to lock (toggle ON/OFF) → Saved to Room DB
   ↓
AppLockService runs in foreground (polls every ~400ms)
   ↓
Detects locked app in foreground?
   ↓ YES
Show LockActivity (PIN / biometric screen)
   ↓
Correct auth → app opens → marked temporarily unlocked in memory
   ↓
User leaves app → auto re-locked
```

---

## Project Structure

```
secHe/
├── app/src/main/
│   ├── java/com/seche/app/
│   │   ├── SecHeApplication.kt          # App singleton, Room DB init
│   │   ├── activities/
│   │   │   ├── SetupAuthActivity.kt     # First-launch PIN setup
│   │   │   ├── MainActivity.kt          # Dashboard with locked apps list
│   │   │   ├── AppPickerActivity.kt     # Browse & toggle all installed apps
│   │   │   └── LockActivity.kt          # Full-screen lock screen with numpad
│   │   ├── adapters/
│   │   │   ├── LockedAppAdapter.kt      # RecyclerView for locked apps
│   │   │   └── AppPickerAdapter.kt      # RecyclerView for app picker
│   │   ├── db/
│   │   │   ├── LockedApp.kt             # Room entity
│   │   │   ├── LockedAppDao.kt          # DAO (queries)
│   │   │   └── AppDatabase.kt           # Room database singleton
│   │   ├── services/
│   │   │   └── AppLockService.kt        # Foreground service — core monitoring loop
│   │   ├── receivers/
│   │   │   └── BootReceiver.kt          # Restarts service after reboot
│   │   └── utils/
│   │       ├── AuthManager.kt           # PIN hashing & verification
│   │       ├── UnlockedAppsCache.kt     # In-memory set of temporarily unlocked apps
│   │       └── UsageStatsHelper.kt      # UsageStats permission check & foreground detection
│   ├── res/
│   │   ├── layout/                      # All XML layouts
│   │   └── values/                      # Colors, strings, themes
│   └── AndroidManifest.xml
├── build.gradle.kts
└── settings.gradle.kts
```

---

## Setup & Installation

### Requirements

- Android Studio Ladybug or newer
- Android SDK 35
- A physical device or emulator running Android 8.0+ (API 26+)

### Steps

1. **Clone / extract** the project and open the `secHe` folder in Android Studio
2. Let Gradle sync finish
3. **Build & run** on your device
4. On first launch, **set your PIN** (minimum 4 digits)
5. When prompted, grant **Usage Access** permission:
   > Settings → Security (or Privacy) → Usage Access → secHe → Enable
6. Tap the **+** button to add apps you want to protect
7. Toggle any app **ON** — it's now locked

> ⚠️ Usage Access permission is required for the lock to function. Without it, the foreground monitoring service cannot detect which app is open.

---

## Permissions

| Permission | Why it's needed |
|---|---|
| `PACKAGE_USAGE_STATS` | Detect which app is in the foreground |
| `FOREGROUND_SERVICE` | Keep the monitoring service alive |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Required on Android 14+ for special-use FGS |
| `RECEIVE_BOOT_COMPLETED` | Restart protection after device reboot |
| `USE_BIOMETRIC` / `USE_FINGERPRINT` | Optional fingerprint / face unlock |

---

## Security Notes

- PINs are **never stored in plaintext**. They are hashed using **PBKDF2WithHmacSHA256** with a random 16-byte salt and stored in `EncryptedSharedPreferences` (AES-256-GCM backed by Android Keystore).
- The unlocked state is **in-memory only** — it resets every time the app is left or the device is rebooted.
- The lock screen blocks the back button and cannot be dismissed without correct authentication.

---

## Known Limitations

- Relies on `UsageStatsManager` polling (~400ms interval), so there may be a brief flash of the locked app before the lock screen appears. This is a system-level limitation on Android.
- On some Android skins (MIUI, One UI), additional "autostart" or "background activity" permissions may need to be granted manually for the foreground service to remain active.
- The app does **not** lock secHe itself (to prevent lockout).

---

## Tech Stack

| Component | Library / API |
|---|---|
| Language | Kotlin |
| Database | Room (with KSP) |
| Secure storage | EncryptedSharedPreferences |
| Biometrics | AndroidX Biometric |
| Service | LifecycleService |
| UI | Material Components, ViewBinding |
| Build | Gradle 8.10.2, AGP 8.7.3, Kotlin 2.1.0 |

---

## License

MIT — free to use and modify.
