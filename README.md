# UsableVault

A privacy-first, zero-trust password manager and SSH terminal client for Android, built with **Jetpack Compose**, **SQLCipher**, and **JSch**.

UsableVault stores all credentials locally inside an encrypted SQLite database with zero cloud sync or telemetry, while allowing you to launch direct SSH sessions to remote servers and virtual machines.

---

## Features

- **Zero-Trust Local Storage**: All vault data is persisted locally in a Room database encrypted with **SQLCipher (256-bit AES)**.
- **Strong Key Derivation**: Master passwords are protected using **PBKDF2-HMAC-SHA256** (600,000 iterations) with random salts and encrypted key envelopes.
- **Biometric & Auto-Lock**: Supports Android `BiometricPrompt` unlock, strict master password validation (12+ characters with uppercase, lowercase, digit, and symbol), and automatic session locking.
- **Credential Management**: Organize, search, and filter login credentials, cards, passkeys, and server/VM SSH access entries.
- **Built-in SSH Terminal**: Connect directly to remote VMs and servers over SSH using **JSch**, complete with host key verification and storage.
- **Security Audit & Password Generator**: Evaluate password strength and reuse across your vault, and generate strong customizable passwords.
- **Clipboard Protection**: Timed clipboard clearing via `ClipboardHelper`.
- **Material 3 UI**: Built with Jetpack Compose, Navigation 3, Adaptive layouts, and customizable themes (Light, Dark, OLED Midnight, Violet Aurora).

---

## Tech Stack

| Component | Technology / Version |
| :--- | :--- |
| **Language** | Kotlin `2.2.10` (JVM 11) |
| **UI Framework** | Jetpack Compose (BOM `2026.05.01`), Material 3, Navigation 3 |
| **Database & Encryption** | Room `2.8.4` (KSP), SQLCipher `4.6.0`, AndroidX Security Crypto `1.1.0` |
| **Authentication** | AndroidX Biometric `1.1.0`, PBKDF2-HMAC-SHA256, AES-256-GCM |
| **SSH Transport** | JSch (`com.github.mwiede:jsch:0.2.23`) |
| **Async & Serialization** | Kotlinx Coroutines `1.11.0`, Kotlinx Serialization `1.11.0` |
| **Preferences** | AndroidX DataStore `1.2.1` |
| **Build System** | Android Gradle Plugin `9.4.1` |

### SDK Requirements

- **Minimum SDK**: Android 8.0 Oreo (API `26`)
- **Compile / Target SDK**: API `37`
- **Package ID**: `com.usablevault.app`

---

## Project Structure

```text
.
├── app/
│   └── src/
│       ├── main/java/com/usablevault/app/
│       │   ├── data/          # Room database, DAOs, entities, mappers, repository
│       │   ├── domain/        # Domain models (VaultItem, CardDetails, PasskeyDetails, SecurityAuditReport)
│       │   ├── security/      # CryptoManager, KeyDerivationManager, VaultKeyManager, Biometric & AutoLock
│       │   ├── ssh/           # JSch SSH transport, host key repository, SSH ViewModel & models
│       │   └── ui/            # Compose screens (auth, vault, security, settings, SSH terminal, theme)
│       ├── test/              # JUnit & coroutine unit tests
│       └── androidTest/       # Instrumented database & Compose tests
├── gradle/                    # Version catalog (libs.versions.toml) & wrapper
└── submission/                # User Guide and QA Report
```

---

## Getting Started

### Prerequisites

- **Android Studio** (supporting AGP `9.4.1` and Kotlin `2.2.10`)
- **JDK 11** or higher
- Android SDK Platform `37`

### Build & Run

Clone the repository and build using the Gradle wrapper:

```bash
git clone https://github.com/Keshav-Chaudhary/UsableVault.git
cd UsableVault
```

**Build Debug APK:**
```bash
./gradlew assembleDebug
```
*(On Windows PowerShell/CMD, use `.\gradlew.bat assembleDebug`)*

**Build & Export Release APK:**
```bash
./gradlew exportApk
```
This builds the release APK and copies it to `APKs/UsableVault-v1.0-Stage1-Release.apk`.

### Running Tests

**Unit tests:**
```bash
./gradlew test
```

**Instrumented tests (requires a connected device or emulator):**
```bash
./gradlew connectedAndroidTest
```

---

## Permissions

- `USE_BIOMETRIC`: Biometric authentication for unlocking the vault.
- `INTERNET` & `ACCESS_NETWORK_STATE`: Used exclusively for user-initiated outbound SSH terminal connections. Vault storage and cryptography are 100% offline.

---

## Documentation

- [User Guide & Security Manual](submission/UsableVault-User-Guide.md)
- [QA Report](submission/QA-REPORT.md)
