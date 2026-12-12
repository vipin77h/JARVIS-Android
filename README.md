# JARVIS — Personal Android AI Assistant

> *"JARVIS — Your personal intelligence. Always organized. Always ready."*

A native, local-first, ₹0-cost personal operating assistant built exclusively for Android using **Kotlin**, **Jetpack Compose (Material 3)**, **Room/SQLite**, **WorkManager**, and **Android-native APIs**.

## Core Architecture (`:app` single-module, clean package separation)

- `com.vipin77h.jarvis.core.command` — Offline bilingual/Hinglish intent engine (`CommandRegistry`), confidence scoring, clarification prompts, and disabled `OptionalCloudAiEngine` interface for V1.
- `com.vipin77h.jarvis.core.database` — Room SQLite database (`JarvisDatabase`) with 13 entities (`UserPreferenceEntity`, `SavedNoteEntity`, `TaskEntity`, `ReminderEntity`, `NotificationRecordEntity`, `OpportunityEntity`, `OpportunitySourceEntity`, `EmailSummaryEntity`, `AcademicNoticeEntity`, `BusinessIdeaEntity`, `ConversationHistoryEntity`, `AutomationRuleEntity`, `ExecutionLogEntity`) and non-destructive migration support.
- `com.vipin77h.jarvis.core.automation` — `AndroidAutomationEngine`, `JarvisNotificationListenerService`, `JarvisQuickSettingsTileService`, and `ReminderAlarmReceiver`.
- `com.vipin77h.jarvis.core.voice` — `JarvisVoiceManager` wrapping Android `SpeechRecognizer` and `TextToSpeech` (`en-IN`, `hi-IN`).
- `com.vipin77h.jarvis.core.opportunities` — All-India B.Sc. (Hons.) Agriculture Examination Radar (`AllIndiaAgriExamCatalog` across 22+ Central, State, Banking/Insurance, PSU, ICAR/ASRB, University & Fellowship portals), 10-point `AgriEligibilityVerifier` (`A/B/C/D` classification), continuous `OfficialPortalMonitor`, deduplicated `AllIndiaExamAlertManager`, `OpportunityScoringEngine`, and `AgriBusinessRadarCatalog` (10-acre Haryana models).
- `com.vipin77h.jarvis.core.planner` — Multi-step `AutonomousTaskPlanner` with step-by-step verification and audit logging.
- `com.vipin77h.jarvis.core.security` — `KeystoreCryptoManager` (Android Keystore AES-GCM) and `PrivacySanitizer` (OTP/password exclusion and log redaction).
- `com.vipin77h.jarvis.core.workers` — WorkManager `PortalSyncWorker` and `DailyBriefingWorker`.
- `com.vipin77h.jarvis.ui` — Futuristic deep black/navy & electric-blue HUD across 6 screens (`Home`, `Assistant`, `Alerts`, `Radar`, `Memory`, `Settings`).

See `FEATURE_STATUS.md`, `BUILD_INSTRUCTIONS.md`, and `SECURITY.md` for verified capabilities and setup steps.
