<div align="center">

# UsableVault

**Zero-Trust Offline Password Manager & Native SSH Terminal for Android**

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026--37)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Encryption](https://img.shields.io/badge/SQLCipher-AES--256-0A66C2?style=for-the-badge&logo=letsencrypt&logoColor=white)](https://www.zetetic.net/sqlcipher/)
[![Issues](https://img.shields.io/github/issues/Keshav-Chaudhary/UsableVault?style=for-the-badge&color=d73a4a)](https://github.com/Keshav-Chaudhary/UsableVault/issues)

<p align="center">
  <a href="#overview">Overview</a> •
  <a href="#architecture--security-model">Architecture & Security</a> •
  <a href="#core-capabilities">Capabilities</a> •
  <a href="#getting-started">Getting Started</a> •
  <a href="#documentation">Documentation</a> •
  <a href="#issue-tracking--roadmap">Roadmap</a>
</p>

</div>

---

## Overview

**UsableVault** is a local-first, zero-trust credential vault and integrated SSH client engineered for Android. Designed for developers, DevOps engineers, and security-conscious users, it unifies encrypted credential management with direct, on-device SSH server access—eliminating cloud dependencies, third-party telemetry, and external credential sync.

### Design Principles

- **Local-First & Zero Telemetry**: All vault records reside exclusively on-device inside an encrypted SQLite container. Network access is restricted strictly to user-initiated SSH sessions.
- **Defense-in-Depth Cryptography**: Combines high-iteration key derivation, envelope encryption, and SQLCipher database encryption.
- **Unified Engineering Workflow**: Store login credentials, payment cards, passkeys, and server/VM SSH profiles in one place, and launch interactive SSH terminal sessions directly from the vault.

---

## Architecture & Security Model

UsableVault follows a clean, layered Android architecture built with **Jetpack Compose**, **Navigation 3**, **Room**, and **Kotlin Coroutines**.

```mermaid
flowchart LR
    UI["UI Layer\nJetpack Compose · Material 3 · Navigation 3"]
    VM["Presentation Layer\nAuthViewModel · VaultViewModel · SecurityViewModel · SshViewModel"]
    SEC["Security & Domain Layer\nKeyDerivationManager · CryptoManager · VaultKeyManager · AutoLockManager"]
    DATA["Encrypted Persistence\nRoom + SQLCipher 4.6.0 · DataStore Preferences"]
    SSH["SSH Transport\nJSch 0.2.23 · SshHostKeyRepository"]

    UI --> VM
    VM --> SEC
    VM --> DATA
    VM --> SSH
    SEC --> DATA
```

### Cryptographic Specifications

| Layer | Mechanism | Configuration / Details |
| :--- | :--- | :--- |
| **Database At-Rest** | SQLCipher (`net.zetetic:sqlcipher-android:4.6.0`) | 256-bit AES encrypted Room database (`usable_vault.db`) |
| **Key Derivation** | PBKDF2-HMAC-SHA256 | 600,000 iterations with per-vault random salt |
| **Envelope & Field Crypto** | AES-256-GCM & Android Keystore | `CryptoManager`, `VaultKeyManager`, `androidx.security:security-crypto` |
| **Authentication** | Master Password + BiometricPrompt | Enforced complexity policy & `androidx.biometric:biometric` |
| **Clipboard Hygiene** | `ClipboardHelper` | Automated timed clearing of copied secrets |
| **SSH Transport** | JSch (`com.github.mwiede:jsch:0.2.23`) | Direct outbound SSH with persistent host-key tracking (`SshHostKeyEntity`) |

---

## Core Capabilities

| Domain | Capabilities |
| :--- | :--- |
| **Vault & Credential Management** | Store and organize Logins, Server/VM SSH access entries, Payment Cards, and Passkeys across categories and folders with instant search and filtering. |
| **Integrated SSH Terminal** | Launch direct interactive SSH sessions to remote hosts and VMs directly from saved server entries via `SshTerminalScreen`. |
| **Security Audit & Generator** | Analyze vault health (`SecurityAuditReport`) for weak or reused passwords, and generate high-entropy passwords with configurable character sets and lengths. |
| **Session & Access Controls** | Configurable auto-lock policies (`AutoLockManager`), brute-force attempt throttling, and one-tap vault locking from Settings. |
| **Adaptive Material 3 UI** | Built with Compose Adaptive layouts and multiple themes: **Light**, **Dark**, **OLED Midnight**, and **Violet Aurora**, plus accessibility text-scaling and reduce-motion support. |

---

## Tech Stack & SDK Requirements

| Component | Version / Artifact |
| :--- | :--- |
| **Package ID** | `com.usablevault.app` |
| **Minimum SDK** | Android 8.0 Oreo (`API 26`) |
| **Compile / Target SDK** | `API 37` |
| **Language & JVM** | Kotlin `2.2.10` · Java `11` |
| **Build System** | Android Gradle Plugin `9.4.1` · KSP `2.3.8` |
| **UI & Navigation** | Jetpack Compose BOM `2026.05.01` · Material 3 · Navigation 3 `1.1.2` · Adaptive `1.3.+` |
| **Persistence** | Room `2.8.4` · SQLCipher `4.6.0` · DataStore Preferences `1.2.1` |
| **Concurrency & Serialization** | Kotlinx Coroutines `1.11.0` · Kotlinx Serialization `1.11.0` |
| **Media & Hardware** | Coil Compose `2.7.0` · CameraX `1.6.1` · Play Services Location `21.3.0` |

---

## Repository Structure

```text
.
├── app/
│   ├── build.gradle.kts                 # App module build config & exportApk task
│   └── src/
│       ├── main/java/com/usablevault/app/
│       │   ├── data/                    # Room DB, DAOs, entities, mappers, VaultRepository
│       │   ├── domain/model/            # VaultItem, CardDetails, PasskeyDetails, SecurityAuditReport
│       │   ├── security/                # Key derivation, AES-GCM, BiometricPrompt, AutoLock, Clipboard
│       │   ├── ssh/                     # JSch transport, host key repository, SSH ViewModel
│       │   └── ui/                      # Compose screens (auth, vault, security, settings, SSH, theme)
│       ├── test/                        # Unit tests (Auth, Domain/Security, Vault, SSH, DB)
│       └── androidTest/                 # Instrumented database & Compose UI tests
├── gradle/
│   └── libs.versions.toml               # Centralized dependency version catalog
├── APKs/                                # Exported release APK output directory
└── submission/                          # User Guide & QA Report
```

---

## Getting Started

### Prerequisites

- **Android Studio** (compatible with AGP `9.4.1` and Kotlin `2.2.10`)
- **JDK 11** or higher
- **Android SDK Platform 37**

### Clone & Build

```bash
git clone https://github.com/Keshav-Chaudhary/UsableVault.git
cd UsableVault
```

Build the debug APK:

```bash
# macOS / Linux
./gradlew assembleDebug

# Windows (PowerShell / CMD)
.\gradlew.bat assembleDebug
```

Build and export the release APK to `APKs/UsableVault-v1.0-Stage1-Release.apk`:

```bash
./gradlew exportApk
```

### Verification & Testing

Run the local JVM unit test suite:

```bash
./gradlew test
```

Run instrumented tests on a connected Android device or emulator:

```bash
./gradlew connectedAndroidTest
```

---

## Permissions & Privacy Posture

UsableVault declares only the minimum permissions required for its core functionality in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) (`android:allowBackup="false"`):

- `USE_BIOMETRIC`: Enables hardware-backed biometric unlock prompts.
- `INTERNET` & `ACCESS_NETWORK_STATE`: Used solely for user-initiated outbound SSH connections. No analytics, crash reporting, or cloud vault synchronization is performed.

---

## Documentation

- [**User Guide & Security Manual**](submission/UsableVault-User-Guide.md) — Installation, onboarding, vault management, SSH workflows, and security architecture.
- [**QA Report**](submission/QA-REPORT.md) — Quality assurance findings and verification summary.

---

## Issue Tracking & Roadmap

Active security hardening and usability improvements are tracked publicly in the [**GitHub Issue Tracker**](https://github.com/Keshav-Chaudhary/UsableVault/issues).

- **Security & Hardening**: Tracked under [`security`](https://github.com/Keshav-Chaudhary/UsableVault/labels/security) (e.g., release build hardening, pre-auth SSH host-key verification, Keystore binding, `FLAG_SECURE`).
- **Usability & Accessibility**: Tracked under [`usability`](https://github.com/Keshav-Chaudhary/UsableVault/labels/usability) (e.g., preference persistence, onboarding validation, TalkBack descriptions, Notes support).

---

## Team & Contributors

Developed as part of the **USS** course project by **Group 14 — Team Balwan X Bozobros**.

> **Development Attribution**: The core application architecture, cryptography, UI, and SSH integration were primarily designed and developed by [**Keshav Chaudhary**](https://github.com/Keshav-Chaudhary). Video creation, QA testing, and debugging were carried out collaboratively by the remaining group members.

| Member | Email | Role |
| :--- | :--- | :--- |
| **Keshav Chaudhary** | `keshav23283@iiitd.ac.in` | Lead Developer & Core Architecture |
| **Harsh** | `harsh24233@iiitd.ac.in` | Video Creation, Testing & Debugging |
| **Krishna Saini** | `krishna24311@iiitd.ac.in` | Video Creation, Testing & Debugging |
| **Jerovin Floyd** | `jerovin23261@iiitd.ac.in` | Video Creation, Testing & Debugging |
| **Vishvanth Iyappan** | `vishvanth23602@iiitd.ac.in` | Video Creation, Testing & Debugging |
