# FEATURE_STATUS.md

Every JARVIS capability is labeled transparently using the required verification statuses:

| Feature / Module | Status | Notes |
| :--- | :--- | :--- |
| Native Kotlin + Jetpack Compose + M3 HUD (6 Screens) | `IMPLEMENTED AND TESTED` | Verified via Robolectric Compose UI navigation tests, Radar tab checks & Gradle debug build. |
| Local-First Room Database (13 Entities + Non-Destructive `MIGRATION_1_2`) | `IMPLEMENTED AND TESTED` | Tested in Robolectric Room persistence and migration v1→v2 preservation suites. |
| JSON Backup & Restore (Storage Access Framework) | `IMPLEMENTED AND TESTED` | Tested roundtrip export/import without broad storage permissions. |
| Offline Command Engine (English / Hindi / Hinglish + Clarification) | `IMPLEMENTED AND TESTED` | Covered by `CommandRegistryTest` including All-India B.Sc. Agriculture exam queries. |
| All-India B.Sc. Agriculture Examination Radar (16 Sectors & 22+ Official Portals) | `IMPLEMENTED AND TESTED` | Monitors NABARD, RBI, IBPS AFO, HPSC/State ADOs, ICAR/ASRB, Universities, AIC, FCI/NSC, UPSC IFoS/CSE, SSC, AIEEA PG, scholarships & internships. |
| 10-Point B.Sc. (Hons.) Ag Eligibility Verifier (A/B/C/D Classification) | `IMPLEMENTED AND TESTED` | Strictly blocks PG-only vacancies (`C. NOT ELIGIBLE`) and isolates third-party links as `D. INSUFFICIENT INFORMATION`. |
| Official Portal HTML Parser, Sub-Portal Discovery & New-vs-Old Notice Detection | `IMPLEMENTED AND TESTED` | Tested in `AllIndiaExamRadarTest` & `OpportunityAndNotificationTest`; live fetch depends on network & portal uptime. |
| Deduplicated New-Notice Exam Alerts & Explicit-Date Deadline Reminders | `IMPLEMENTED AND TESTED` | Deduplication & 48h reminder scheduling verified in Robolectric (`AllIndiaExamAlertManager`); device notification tray delivery requires physical device check. |
| Notification Classification, Deduplication & OTP Exclusion | `IMPLEMENTED AND TESTED` | Covered by unit tests (`NotificationClassifier` + `PrivacySanitizer`). |
| Agri Opportunity Radar (10-Acre Haryana Low-Capex Models) | `IMPLEMENTED AND TESTED` | Clearly labeled `ESTIMATED_MODEL` with risk/profit disclaimers. |
| Voice Input (`SpeechRecognizer`) & Spoken Replies (`TextToSpeech`) | `IMPLEMENTED BUT NOT DEVICE-VERIFIED` | Uses real Android SDK APIs; requires physical Android microphone & TTS engine verification. |
| App Launching (`PackageManager`), Alarms (`AlarmClock`) & Calendar Intents | `IMPLEMENTED BUT NOT DEVICE-VERIFIED` | Uses real Android Intents; requires physical device verification with installed target apps. |
| WhatsApp Draft Preparation & Android Sharesheet | `IMPLEMENTED BUT NOT DEVICE-VERIFIED` | Requires explicit user confirmation before opening WhatsApp or Sharesheet. |
| Quick Settings Tile & Home-Screen App Shortcuts | `IMPLEMENTED BUT NOT DEVICE-VERIFIED` | Configured in `AndroidManifest.xml` & `jarvis_shortcuts.xml`. |
| WorkManager Periodic Sync & Daily Briefing Notifications | `IMPLEMENTED BUT NOT DEVICE-VERIFIED` | Runs within Android battery/network constraints (not exact-minute). |
| Biometric App Lock (`androidx.biometric`) | `IMPLEMENTED BUT NOT DEVICE-VERIFIED` | Requires physical device fingerprint/PIN enrollment. |
| Notification Listener (`NotificationListenerService`) | `REQUIRES USER PERMISSION` | User must grant Notification Access in Android Settings; historical alerts cannot be read. |
| Microphone (`RECORD_AUDIO`) & Notifications (`POST_NOTIFICATIONS`) | `REQUIRES USER PERMISSION` | Requested at runtime with graceful fallback when denied. |
| Gmail API Read-Only OAuth Integration | `REQUIRES EXTERNAL CONFIGURATION` | Awaits external Google Cloud OAuth Client ID; never asks for Gmail password. |
| Optional Future Cloud AI Integration | `PLANNED` | `OptionalCloudAiEngine` interface defined; intentionally disabled in V1 (`₹0` offline mode). |
| Always-On Sub-0.5s Background Hotword Detection ("Hey JARVIS") | `UNSUPPORTED` | Continuous background hotword DSP requires OEM/paid SDKs; V1 uses push-to-talk, Quick Settings tile, and home-screen shortcuts. |
