# UsableVault User Guide & Security Manual
**Version 1.0 (SSH Beta Release 2026-11-17)**  
*Package ID: `com.usablevault.app` | Architecture: Modern Jetpack Compose, SQLCipher, PBKDF2, AES-256-GCM & JSch SSH Transport*

---

## 1. App Introduction & System Requirements

### 1.1 Overview
**UsableVault** is a privacy-first, zero-trust password manager and SSH VM terminal client built specifically for Android. It enables users to securely store, organize, generate, and audit login credentials and virtual machine/server access credentials, as well as launch direct SSH remote terminal sessions to virtual machines, cloud instances, and local network servers.

All sensitive vault data is stored locally in an encrypted database using **SQLCipher (256-bit AES)**. Master keys are protected via **PBKDF2-HMAC-SHA256** key derivation with 600,000 iterations, random salts, and encrypted key envelopes stored in Android Shared Preferences.

### 1.2 System & Hardware Requirements
* **Minimum Operating System**: Android 8.0 (Oreo) / API Level 26 or higher.
* **Recommended Target OS**: Android 14+ (API Level 34 / API Level 37).
* **Architecture Support**: `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`.
* **RAM Requirement**: 2 GB minimum (4 GB+ recommended for optimal PBKDF2 key derivation and SSH socket streaming speed).
* **Storage Space**: 60 MB free internal storage.
* **Network Requirement**: **Direct Outbound SSH Connections Only**. Database encryption and master key storage are 100% local with zero cloud database sync or telemetry. UsableVault includes `android.permission.INTERNET` specifically to enable user-initiated direct outbound SSH connections over port 22 to remote virtual machines and servers.

---

## 2. Android Installation Instructions (Sideloading & Play Protect)

Because UsableVault is provided as a standalone Beta Android Application Package (`.apk`), follow these steps to install the app on your device:

### 2.1 Step-by-Step Sideloading Instructions
1. **Download the APK File**:
   - Save `UsableVault-SSH-Beta.apk` (or `UsableVault-Release-Signed.apk`) to your Android device's Downloads directory.
2. **Enable Installation from Unknown Sources**:
   - Open Android **Settings** -> **Apps** (or **Security & Privacy**).
   - Select your file manager app (e.g., *Files by Google*, *Samsung My Files*, or Chrome).
   - Toggle **Allow from this source** to ON.
3. **Launch the Installer**:
   - Open your file manager app, navigate to `Downloads`, and tap `UsableVault-SSH-Beta.apk`.
   - Tap **Install** when prompted by the Android Package Installer.

### 2.2 Google Play Protect Prompts
* If Google Play Protect displays a warning stating *"Unrecognized App"* or *"Blocked by Play Protect"*:
  1. Tap **More details** (or **Details**).
  2. Tap **Install anyway (unsafe)**.
  3. *Note*: Play Protect displays this warning for manually sideloaded APKs that are not yet distributed through Google Play Store. UsableVault carries zero background tracking code or telemetry.

---

## 3. First Launch & Vault Creation

When launching UsableVault for the first time, you are presented with the **Vault Creation Screen**.

### 3.1 Initial Database Initialization
* Upon initial boot, UsableVault checks for an existing encrypted database file (`usable_vault.db`).
* If no database exists, the app initializes a new SQLCipher storage container protected by your Master Password.

### 3.2 Setting Up Your Vault
1. Launch the app from your device app drawer.
2. The welcome screen prompts you to **Create Master Password**.
3. Re-enter the password in the **Confirm Master Password** field.
4. Tap **Create Vault & Secure Data**.
5. The system performs cryptographic initialization, generates a 32-byte master key salt, runs 600,000 PBKDF2 iterations, creates the master key envelope, and unlocks your new empty vault.

---

## 4. Master Password Setup & Unlock Flow

### 4.1 Live Master Password Validation Criteria
UsableVault enforces strict master password policies to guard against brute-force attacks. As you type your new Master Password, live feedback indicators evaluate your input against 5 security rules:

| Security Rule | Criteria | Live Feedback Status |
| :--- | :--- | :--- |
| **Minimum Length** | At least 12 characters long | Required |
| **Uppercase Letter** | At least one capital letter (`A-Z`) | Required |
| **Lowercase Letter** | At least one lowercase letter (`a-z`) | Required |
| **Number** | At least one numeric digit (`0-9`) | Required |
| **Special Character** | At least one symbol (`!@#$%^&*()_+-=[]{}|;:,.<>?`) | Required |

> **Important**: The **Create Vault** / **Set Master Password** button remains disabled until all 5 security rules show green checkmarks and both password entries match perfectly.

### 4.2 Standard Unlock Flow
1. Open UsableVault.
2. Enter your Master Password into the unlock input field.
3. Tap **Unlock Vault** (or press Enter on your keyboard).
4. Upon successful key derivation and DB decryption, your vault session unlocks instantly.
5. If an incorrect password is entered, an error notification ("Invalid Master Password") appears, and database access is denied.

---

## 5. App Navigation

UsableVault features a clean, responsive Material 3 navigation bar situated at the bottom of the screen with 4 primary tabs:

```
+------------------+------------------+------------------+------------------+
|    [Vault]       |    [Search]      |    [Security]    |   [Settings]     |
| Main Credentials | Fast Filtering   | Audit & Gen      | Theme & Vault    |
+------------------+------------------+------------------+------------------+
```

1. 🔑 **Vault Tab**: The default main dashboard displaying all stored items categorized into Logins and Server/VM Access credentials with quick actions (Copy Password, Connect via SSH, Toggle Favorite, Edit, Delete).
2. 🔍 **Search Tab**: Instant real-time filter engine across titles, usernames, URLs, VM names, and IP addresses, featuring category chips (*All, Logins, Work, Personal*).
3. 🛡️ **Security Tab**: Houses the **Password Generator** with customizable parameters and the **Security Audit** analyzer assessing password strength, reuse, and weak credentials.
4. ⚙️ **Settings Tab**: Provides vault state control (**Lock Vault Now**), appearance themes (Light, Dark, OLED Midnight, Violet Aurora), text scaling, reduce motion toggles, and **Change Master Password**.

---

## 6. Managing Login Credentials (Add, View, Edit, Delete)

The **Logins** credential type allows you to store online accounts, website credentials, and app passwords.

### 6.1 Adding a Login Credential
1. On the **Vault** tab, tap the floating **+ Add Credential** button.
2. Select **Login** as the credential type.
3. Fill in the credential fields:
   * **Title**: e.g. *GitHub Account*, *Corporate Email*, *Banking Portal*.
   * **Category**: Choose *Personal*, *Work*, or *Logins*.
   * **Username / Email**: Account identity.
   * **Password**: Account secret (use built-in generator or enter custom).
   * **Website URL**: (Optional) e.g., `https://github.com`.
   * **Notes**: (Optional) Backup codes, security hints, PINs.
4. Tap **Save Credential**.

### 6.2 Viewing, Editing & Deleting
* **View**: Tap any login item card in the list to open the detailed view bottom sheet, displaying full metadata and password visibility toggles.
* **Edit**: Tap the pencil/edit icon on the item card or detail view to modify any field, then tap **Update**.
* **Delete**: Tap the trash icon on the item card. A confirmation dialog will ask *"Are you sure you want to delete this credential?"*. Tap **Delete** to permanently remove it from the encrypted database.

---

## 7. Managing Server / VM Credentials & Interactive SSH Terminal

UsableVault provides dedicated VM credential management paired with an integrated **Interactive Remote SSH Terminal** for DevOps engineers and system administrators.

### 7.1 4-Field VM Credential Creation
Server / VM Access credentials strictly utilize **EXACTLY** 4 distinct fields:

1. 💻 **VM Name**: Virtual machine, server, or container hostname (e.g., `prod-db-cluster-01`, `ubuntu-dev-box`).
2. 🌐 **IP Address**: Remote IPv4, IPv6, or domain address (e.g., `192.168.1.100`, `10.0.4.15`, `ssh.myserver.com`).
3. 👤 **Username**: SSH login user identity (e.g., `root`, `ubuntu`, `admin`, `sysadmin`).
4. 🔑 **Password**: SSH authentication secret or account password.

To save a VM credential:
1. Tap **+ Add Credential** on the Vault screen.
2. Select **Server / VM Access** tab.
3. Fill in all 4 fields (**VM Name**, **IP Address**, **Username**, **Password**).
4. Tap **Save Credential**.

---

### 7.2 Connecting via SSH ("Connect via SSH" Button)
* Open the **Credential Detail View** for any Server / VM Access item.
* Tap the prominent **Connect via SSH** button (featured alongside Copy Password, Edit, and Delete).
* UsableVault initiates an asynchronous network connection using JSch (`com.github.mwiede:jsch:0.2.23`) to the target host on SSH Port 22.

---

### 7.3 Host Key Verification & TOFU Security
UsableVault implements strict Host Key Verification to prevent Man-in-the-Middle (MITM) attacks and DNS spoofing:

1. **Trust On First Use (TOFU) Approval Dialog**:
   - When connecting to a remote host for the first time, UsableVault retrieves the host's public key and calculates its cryptographic SHA-256 fingerprint (formatted as `SHA256:Base64EncodedHash...`).
   - A secure TOFU modal dialog is presented to the user displaying:
     - Target Host IP / Hostname
     - Key Type (e.g., `ssh-rsa`, `ecdsa-sha2-nistp256`, `ssh-ed25519`)
     - Complete SHA-256 Fingerprint
   - Tap **Trust & Save** to accept the host key. UsableVault saves the fingerprint in the local encrypted Room database (`ssh_host_keys` table).
   - Tap **Cancel** to abort the connection attempt.

2. **Fingerprint Mismatch Security Alert**:
   - If a host key changes on a previously trusted server, UsableVault halts the connection instantly and presents a high-priority **Host Key Security Alert**:
     - *"WARNING: REMOTE HOST IDENTIFICATION HAS CHANGED!"*
     - Displays the **Stored Fingerprint** vs. the **Pending Host Fingerprint**.
     - Warns of potential traffic interception or compromised host keys.
     - Connection is blocked until resolved or updated by the user.

---

### 7.4 Interactive Remote Terminal UI
Once authenticated and verified, the **SSH Terminal Screen** opens, providing a full interactive remote shell session:

* 📟 **Monospace Output Screen**: Displays real-time terminal output in a clean dark container using `FontFamily.Monospace`, auto-scrolling as new output arrives from the SSH channel.
* ⌨️ **Real-Time Command Input Field**: An integrated text field allowing users to type commands with IME support.
* 📤 **Send Button**: Tap the **Send** button (or press keyboard Enter) to transmit the command directly to the active SSH shell stream.
* 🧹 **Clear Output Action**: Tap the cleaning/clear icon in the header to purge the current terminal output buffer.
* 🔌 **Disconnect / Close Action**: Tap the power/disconnect icon or back arrow to cleanly close SSH shell channels, terminate socket streams, and safely return to the vault.

---

## 8. Search and Category Navigation

UsableVault provides zero-latency instant search across all encrypted credentials.

### 8.1 Search Functionality
* Tap the 🔍 **Search** tab on the navigation bar (or the top search bar in Vault).
* Type any search query. Search matches:
  * Website/Account Titles
  * Usernames and Email addresses
  * Server / VM Names
  * IP Addresses
  * Notes text
* Search results update dynamically with every keystroke.

### 8.2 Category Filtering Chips
Quickly filter search results and main vault views by selecting category chips:
* **All**: Displays all stored credentials without filtering.
* **Logins**: Filters to standard web/app login entries.
* **Work**: Displays entries tagged with the *Work* category.
* **Personal**: Displays entries tagged with the *Personal* category.

---

## 9. Password Generator

The built-in **Password Generator** on the **Security** tab enables creation of cryptographically secure random passwords using `java.security.SecureRandom`.

### 9.1 Customizable Parameters
* **Length Slider**: Adjustable password length from 8 to 64 characters (default: 16 characters).
* **Include Uppercase (`A-Z`)**: Toggle capital letters.
* **Include Lowercase (`a-z`)**: Toggle lowercase letters.
* **Include Numbers (`0-9`)**: Toggle digits.
* **Include Special Characters (`!@#$%^&*`)**: Toggle symbols.

### 9.2 Usage & Quick Actions
* **Regenerate**: Tap the refresh icon to instantly produce a new password.
* **Copy to Clipboard**: Tap **Copy Password** to copy the generated string to the Android clipboard (triggers 30-second auto-clear timer).
* **Use in Credential**: When creating or editing a credential, tapping the generator icon automatically populates the password field with a fresh secure password.

---

## 10. Security Audit & Password Strength

UsableVault actively monitors the health of your stored passwords on the **Security** tab.

### 10.1 Password Strength Analysis
Every password in your vault is evaluated against entropy formulas and classified into strength categories:
* 🔴 **Very Weak / Weak** (< 40 bits of entropy or under 8 characters)
* 🟡 **Fair / Medium** (40-65 bits of entropy)
* 🟢 **Strong / Very Strong** (> 65 bits of entropy with diverse character sets)

### 10.2 Vault Audit Dashboard
The Security tab summarizes:
* **Overall Vault Security Score**: 0% to 100% security rating.
* **Reused Passwords Warning**: Highlights identical passwords used across multiple accounts to eliminate credential stuffing risks.
* **Weak Passwords Count**: Identifies credentials that require immediate password updates.
* **Old Passwords / Insecure Accounts**: Prompts action to rotate vulnerable credentials.

---

## 11. Favourite Handling

UsableVault allows you to star frequently accessed credentials for immediate access.

### 11.1 Starring Items
* On any item card in the Vault or Search screens, tap the **Star / Heart icon** to mark it as a **Favorite**.
* Alternatively, toggle the **Favorite** switch inside the Edit Credential screen.

### 11.2 Favorites Section
* At the top of the **Vault** tab, a dedicated **Favorites** horizontal carousel / section displays all starred items.
* Starred credentials remain anchored at the top of the dashboard for quick one-tap copying.

---

## 12. Clipboard Auto-Clear Behavior

To prevent shoulder surfing and unauthorized pasteboard access by third-party background applications, UsableVault implements strict clipboard hygiene:

### 12.1 Auto-Clear Mechanics
* When you tap **Copy Password** or **Copy Username** on any credential item or generator card:
  1. The secret is copied to the system `ClipboardManager`.
  2. A toast notification appears: *"Copied to clipboard. Will auto-clear in 30 seconds."*
  3. A background task (`CoroutineScope` delay timer) schedules clipboard sanitization.
  4. Exactly **30 seconds** after copy, UsableVault clears the primary clip buffer if it still contains the sensitive copied text.
* Android 13+ Sensitive Clip Flag (`EXTRA_IS_SENSITIVE`) is automatically appended to prevent OS keyboard previews from displaying copied passwords.

---

## 13. Lock Vault & Appearance Settings

The **Settings** tab allows complete customization of user experience and vault security behavior.

### 13.1 Lock Vault Toggles & Session Security
* **Lock Vault Now**: Instantly purges the master key from memory, closes the active SQLCipher database connection, and returns the app to the Master Password Unlock screen.
* **Automatic Inactivity Lock**: If the app is sent to the background or the screen turns off, vault session locks automatically.

### 13.2 Appearance Themes
UsableVault supports 4 distinct Material 3 color themes tailored for mobile displays:

| Theme Name | Description & Target Display |
| :--- | :--- |
| **Light Theme** | Clean, high-contrast crisp light theme for daytime viewing. |
| **Dark Theme** | Standard dark theme with charcoal background and soft accents. |
| **OLED Midnight** | True pure-black (`#000000`) theme optimized for AMOLED screens to save battery. |
| **Violet Aurora** | Vibrant deep violet and magenta expressive theme. |

### 13.3 Display & Accessibility Adjustments
* **Text Scaling**: Toggle between Normal, Large, and Extra Large font sizes across all screens.
* **Reduce Motion**: Disable transition animations for users with motion sensitivity or to speed up lower-spec hardware performance.

### 13.4 Change Master Password Flow
1. Navigate to **Settings** -> **Change Master Password**.
2. Enter your **Current Master Password**.
3. Enter your **New Master Password** (must fulfill all 5 validation rules).
4. Re-enter **Confirm New Master Password**.
5. Tap **Update Master Password**.
6. UsableVault re-encrypts the master key envelope using a fresh salt and new PBKDF2 key, updating `usable_vault.db` seamlessly.

---

## 14. Privacy & Local Data-Storage Security Architecture

UsableVault is engineered under strict privacy-by-design standards:

```
[Master Password]
       │
       ▼
[PBKDF2-HMAC-SHA256 (600,000 iterations + 32-byte salt)]
       │
       ▼
[Derived Key Enveloping Key (KEK)] ──decrypts──► [Master Encryption Key (MEK)]
                                                        │
                                                        ▼
                                            [SQLCipher 256-bit AES DB]
                                              (`usable_vault.db`)
                                                        │
                                    ┌───────────────────┴───────────────────┐
                                    ▼                                       ▼
                       [Encrypted Vault Credentials]         [Trusted SSH Host Keys]
                                                              (`ssh_host_keys` Table)
```

### 14.1 Network & Data Isolation Architecture
* **100% Local Encrypted Database**: Vault entries and trusted SSH fingerprints are stored strictly on-device in `usable_vault.db` under SQLCipher 4.x (256-bit AES-CBC). Zero data is synced to cloud servers.
* **Zero Telemetry**: No tracking SDKs, analytics beacons, or remote log reporting services exist in the application codebase.
* **Direct SSH Outbound Transport**: The `android.permission.INTERNET` permission is restricted exclusively to user-initiated outbound SSH connections over port 22 using JSch (`com.github.mwiede:jsch:0.2.23`).

### 14.2 Encrypted Database Specification
* **Database File**: `usable_vault.db` stored in internal app sandboxed storage (`/data/user/0/com.usablevault.app/databases/`).
* **Encryption Standard**: SQLCipher 4.x with 256-bit AES-CBC encryption.
* **Key Derivation**: PBKDF2-HMAC-SHA256 utilizing 600,000 iterations to withstand dedicated GPU brute-force attacks.
* **Room Migration v2**: Database includes schema version 2 with `ssh_host_keys` table storing trusted host fingerprints.

---

## 15. Troubleshooting & Common Errors

### 15.1 Frequently Encountered Issues

| Issue / Error | Cause | Resolution |
| :--- | :--- | :--- |
| **"Invalid Master Password"** | Typographical error when unlocking. | Verify caps lock and keyboard layout. Enter exact password set during creation. |
| **"Password does not meet security criteria"** | Missing required uppercase, lowercase, digit, or special symbol during password creation. | Review live criteria checklist and ensure password length is $\ge 12$ characters. |
| **"Failed to connect to SSH server"** | Remote VM is unreachable or SSH service is down. | Check IP address, verify port 22 is open, and ensure device has active Wi-Fi/data connection. |
| **"Host Key Fingerprint Mismatch"** | Remote server key changed or potential MITM attack. | Verify server public key. Clear stored host key in DB or confirm trusted host identity. |
| **App re-prompts for Master Password after switching apps** | Normal security feature (Auto-Lock on background pause). | Enter Master Password to resume session. |
| **Clipboard didn't auto-clear** | Device vendor background manager restricted app coroutine. | Tap "Lock Vault" or copy a blank space to manually purge clipboard. |
| **Play Protect warning on install** | Normal warning for sideloaded Beta APKs. | Tap *More details* -> *Install anyway*. |

---

## 16. Important Warnings & Data Safety Rules

> [!CAUTION]
> **READ CAREFULLY BEFORE USING USABLEVAULT**

1. **NO MASTER PASSWORD RECOVERY**:
   Because UsableVault is 100% offline and uses zero-knowledge encryption, **there is no "Forgot Password" or password reset option**. If you forget your Master Password, **ALL STORED CREDENTIALS WILL BE PERMANENTLY UNRECOVERABLE**.
2. **HOST KEY SECURITY & MITM WARNINGS**:
   Never ignore a Host Key Fingerprint Mismatch warning when connecting to a remote VM via SSH unless you have verified that the remote server's host key was legitimately regenerated by your system administrator.
3. **BACKUP RESPONSIBILITY**:
   Since data is stored exclusively on your physical device, backing up your device or exporting credentials before performing device factory resets, OS upgrades, or device transfers is mandatory.
4. **SESSION RESETS ON APP UNINSTALL**:
   Uninstalling the UsableVault app from Android will completely wipe the app sandbox directory, deleting `usable_vault.db` and all master key envelopes permanently.
5. **SECURE MASTER PASSWORD STORAGE**:
   Write down your Master Password and store it in a physically secure location (such as a fireproof safe) when initializing your vault for the first time.

---
*UsableVault SSH Beta Documentation - Product Engineering Team*
