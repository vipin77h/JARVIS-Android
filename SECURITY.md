# SECURITY.md

## Security & Privacy Guarantees

1. **Local-First Storage**: Notes, tasks, reminders, business ideas, notification records, and chat history stay on-device in `jarvis_local.db` (Room/SQLite) and Jetpack DataStore.
2. **Android Keystore Protection**: `KeystoreCryptoManager` uses `AndroidKeyStore` (`AES/GCM/NoPadding`, 256-bit) for encrypting sensitive local tokens without hardcoded keys.
3. **OTP & Credential Exclusion**: `PrivacySanitizer` inspects incoming notifications before storage and drops any message containing OTPs, PINs, CVVs, passwords, or 2FA codes. Execution logs also redact sensitive patterns.
4. **No Silent Actions**:
   - Microphone listening (`SpeechRecognizer`) only runs after explicit `RECORD_AUDIO` permission and visible UI activation.
   - WhatsApp drafts require explicit confirmation in an `AlertDialog` before opening WhatsApp or Android Sharesheet.
   - Sending Gmail messages is not automated; Gmail OAuth is unconfigured (`AWAITING_EXTERNAL_CONFIGURATION`) and JARVIS never asks for your Gmail password.
5. **Least-Privilege Permissions**:
   - No `READ_EXTERNAL_STORAGE` or `READ_MEDIA_*` permissions (JSON backup/restore uses Android Storage Access Framework).
   - No `QUERY_ALL_PACKAGES` permission (uses targeted `<queries>` declarations in `AndroidManifest.xml`).
   - Optional Biometric App Lock (`androidx.biometric`) protects app launch when enabled in Settings.
6. **Zero Cloud Leakage**: Cloud AI is disabled in V1 (`DisabledCloudAiEngine`), so no personal records leave the device.
