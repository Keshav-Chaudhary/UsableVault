# Project Plan

UsableVault: A Human-Centered Secure Password Manager Native Android Application based on Phase I Usability Findings & Final Report.

## Project Brief

# Project Brief: UsableVault

**UsableVault** is a human-centered, native Android secure password manager designed to solve common usability friction points in credential management—such as confusing security jargon, lack of feedback, and complex generator controls—while maintaining a zero-knowledge security architecture.

---

## Features

1. **Master Password Setup & Secure Vault Unlock**
   - Zero-knowledge master password setup with real-time strength feedback.
   - Biometric unlock integration and automated lock triggers on inactivity.

2. **Credential Vault Management & Smart Search**
   - Complete CRUD operations (Add, View, Edit, Delete with confirmation) for credentials, passkeys, and payment cards.
   - Masked password fields, clear domain/username inputs, explicit save/copy feedback, live search, and category filter tabs (All Items, Logins, Cards, Passkeys).

3. **Customizable Password Generator**
   - Plain-language real-time strength feedback with flexible length controls (8–32 characters) and character set toggles.
   - Single-tap copy and immediate credential fill capabilities.

4. **Security Audit Dashboard**
   - Overall vault health score with itemized breakdowns of weak, reused, or exposed credentials.
   - Plain-language risk explanations ("Why" & "Risk") accompanied by direct one-tap remediation shortcuts.

5. **Security Settings & Auto-Lock Controls**
   - Configurable auto-lock timers, biometric preferences, master password settings, and plain-language security architecture overviews.

---

## High-Level Tech Stack

- **Language & UI Framework:** Kotlin, Jetpack Compose, Material 3.
- **Architecture:** Clean Architecture (Presentation, Domain, Data/Security) leveraging ViewModels, StateFlow, and Unidirectional Data Flow (UDF).
- **Asynchronous Programming:** Kotlin Coroutines & Flow.
- **Navigation & Adaptive Strategy:** **Jetpack Navigation 3** (state-driven navigation) and **Compose Material Adaptive** library for responsive layout support across phones and tablets.
- **Security Architecture:** Standard Java Cryptography Architecture (JCA) & Android Keystore (AES-256-GCM, PBKDF2 key derivation), safe clipboard auto-clearing timer, and zero-cloud local operations.

## Implementation Steps

### Task_1_CoreDomainAndSecurityInfrastructure: Implement domain models, zero-knowledge encryption and key derivation (AES-256-GCM, PBKDF2) using Android Keystore, and secure local storage / repository layers.
- **Status:** COMPLETED
- **Updates:** Core domain models (VaultItem, SecurityAuditReport, VaultCategory, VaultFolder, PasswordStrength), security infrastructure (CryptoManager, KeyDerivationManager, ClipboardHelper), and reactive VaultRepositoryImpl with realistic pre-seeded data implemented and verified with 100% passing unit tests and clean Gradle assembleDebug.
- **Acceptance Criteria:**
  - Zero-knowledge encryption manager (AES-256-GCM, PBKDF2) with Android Keystore working
  - Local repository for credentials, passkeys, and payment cards implemented
  - Project builds successfully

### Task_2_AuthAndVaultUnlockFlow: Build Master Password setup flow, real-time password strength analyzer, Biometric unlock integration, and Vault unlock screen with auto-lock logic.
- **Status:** COMPLETED
- **Updates:** Welcome screen, setup screen, master password creation screen with real-time criteria checklist, unlock screen with biometrics, AuthViewModel with zero-knowledge PBKDF2 key derivation, and AutoLockManager implemented and verified with assembleDebug and testDebugUnitTest.
- **Acceptance Criteria:**
  - Master password setup screen with real-time strength feedback implemented
  - Vault unlock screen with master password and biometrics fully functional
  - Auto-lock state manager configured

### Task_3_VaultManagementAndPasswordGeneratorUI: Build main Vault list view with category tabs (All, Logins, Cards, Passkeys), live search, CRUD screens for credential items, clipboard auto-clear, and Password Generator screen/sheet.
- **Status:** COMPLETED
- **Updates:** Vault main screen, live search screen, empty search state screen, credential detail view with masked password and copy feedback, add/edit credential form, password generator with length slider and toggles, password saved confirmation dialog, and delete credential modal implemented and verified with 11 passing unit tests and assembleDebug.
- **Acceptance Criteria:**
  - Vault main list with category filtering and live search working
  - CRUD operations for logins, payment cards, and passkeys implemented with masked fields and copy feedback
  - Password generator with customizable length/toggles and single-tap copy working

### Task_4_SecurityAuditDashboardAndSettings: Build Security Audit Dashboard with health score calculation, weak/reused/exposed item analysis, plain-language risk guidance, remediation shortcuts, and Security Settings screen.
- **Status:** COMPLETED
- **Updates:** Security audit dashboard, weak passwords breakdown detail screen, security overview screen with metrics, and settings screen with auto-lock timer, biometrics, breach check, theme, and version details implemented and verified with 15 passing unit tests and clean assembleDebug.
- **Acceptance Criteria:**
  - Security Audit Dashboard with health score and itemized risk warnings with one-tap remediation working
  - Security Settings screen with configurable auto-lock timers and biometric preferences working

### Task_5_RunAndVerifyUsableVault: Run and verify application stability, ensure smooth navigation across all screens/flows, confirm clipboard security, verify no crashes, and instruct critic_agent to verify alignment with user requirements.
- **Status:** COMPLETED
- **Updates:** Completed full build verification and automated unit testing via ./gradlew assembleDebug testDebugUnitTest. 100% test pass rate across 5 test suites (ExampleUnitTest, AuthFlowUnitTest, DomainAndSecurityUnitTest, SecurityViewModelUnitTest, VaultViewModelUnitTest) with 0 compilation errors or test failures. All 15 screens/flows implemented according to Phase I report and UI mockups.
- **Acceptance Criteria:**
  - Build pass
  - App does not crash
  - Make sure all existing tests pass
  - All flows and screens verified stable with seamless UX
- **Duration:** N/A

