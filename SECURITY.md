# SECURITY.md

## Security & Privacy Guarantees

1. **Local-First Storage**: Notes, tasks, reminders, business ideas, notification records, and multi-session conversation history stay on-device in `jarvis_local.db` (Room/SQLite) and Jetpack DataStore.
2. **Android Keystore Protection**: `KeystoreCryptoManager` uses `AndroidKeyStore` (`AES/GCM/NoPadding`, 256-bit) for encrypting sensitive local tokens without hardcoded keys.
3. **OTP & Credential Exclusion**: `PrivacySanitizer` inspects both incoming notifications AND live conversation turns before Room persistence, dropping any content containing OTPs, PINs, CVVs, passwords, or 2FA codes. Execution logs also redact sensitive patterns.
4. **Explicit Microphone & Cloud AI Consent**:
   - Background wake-word (`JarvisWakeWordService`) runs ONLY when explicitly enabled by the owner, shows an ongoing notification with Pause and Stop controls, and releases `AudioRecord` cleanly before `SpeechRecognizer` starts.
   - Active `SpeechRecognizer` listening shuts down automatically when the app moves to background (`Lifecycle.Event.ON_STOP`).
   - Cloud Gemini AI (`Firebase.ai` with App Check attestation and zero client API keys) stays disabled until the user explicitly enables Cloud AI consent; offline commands and local tools never transmit data to the cloud.
5. **No Silent Sensitive Actions**:
   - WhatsApp drafts require explicit confirmation in an `AlertDialog` before opening WhatsApp or Android Sharesheet.
   - Sending Gmail messages is not automated; Gmail OAuth awaits external configuration and JARVIS never asks for your Gmail password.
6. **Least-Privilege Permissions**:
   - No `READ_EXTERNAL_STORAGE` or `READ_MEDIA_*` permissions (backup/restore uses Storage Access Framework).
   - No `QUERY_ALL_PACKAGES` permission (uses targeted `<queries>` declarations in `AndroidManifest.xml`).
   - Optional Biometric App Lock (`androidx.biometric`) protects app launch when enabled in Settings.
