# FEATURE_STATUS.md

Every JARVIS capability is labeled transparently:

| Feature / Module | Status | Notes |
| :--- | :--- | :--- |
| Native Kotlin + Jetpack Compose + M3 Voice-First HUD | `IMPLEMENTED AND TESTED` | Verified via Robolectric Compose UI tests across Mode A (Commands), Mode B (Live AI), Alerts, Radar, Memory, and Settings. |
| Local-First Room Database (15 Entities + `MIGRATION_1_2` & `MIGRATION_2_3`) | `IMPLEMENTED AND TESTED` | Verified multi-session Live Conversation persistence, search, session deletion, OTP filtering, and JSON backup roundtrip. |
| Offline Command Engine & Multi-Step Decomposition | `IMPLEMENTED AND TESTED` | Covered by `CommandRegistryTest` (Hinglish/English/Hindi, `"at 7 PM"` reminders, `"open Chrome and search"`, navigation, tasks, notes, alarms, unsupported toggles). |
| Offline `"Hey JARVIS"` Wake-Word DSP (`HeyJarvisWakeWordDetector`) | `IMPLEMENTED AND TESTED` | Synthetic 16kHz PCM unit tests verify two-syllable speech-band detection, clap/noise rejection, monologue cutoff, and DTW owner calibration (`WakeWordDetectorTest`). |
| Live Conversation Brain (`ConversationEngine`) | `IMPLEMENTED AND TESTED` | Verified consent gate, multi-turn history retention, mid-conversation tool routing, and transparent error propagation (`ConversationEngineTest`). |
| All-India B.Sc. Agriculture Examination Radar (16 Sectors & 22+ Official Portals) | `IMPLEMENTED AND TESTED` | Monitors NABARD, RBI, IBPS AFO, HPSC/State ADOs, ICAR/ASRB, Universities, AIC, FCI/NSC, UPSC IFoS/CSE, SSC, AIEEA PG, scholarships & internships. |
| Notification Classification, Deduplication & OTP Exclusion | `IMPLEMENTED AND TESTED` | Covered by unit tests (`NotificationClassifier` + `PrivacySanitizer`). |
| Background Wake-Word Foreground Service (`JarvisWakeWordService`) | `IMPLEMENTED BUT NOT DEVICE-VERIFIED` | `foregroundServiceType="microphone"` with persistent Pause/Stop controls and clean `AudioRecord` release before `SpeechRecognizer` handoff; Android OEM battery limits & lock-screen BAL restrictions vary by phone. |
| Live `SpeechRecognizer` Continuous Loop, Echo Guard & Barge-In | `IMPLEMENTED BUT NOT DEVICE-VERIFIED` | Uses real Android `SpeechRecognizer`, `TextToSpeech` `UtteranceProgressListener`, and `AudioManager` focus; requires physical device mic/speaker check. |
| Firebase AI Logic Gemini Streaming (`gemini-4-hydrogen` + `gemini-3.5-flash-lite`) | `IMPLEMENTED BUT NOT DEVICE-VERIFIED` | Uses App Check attestation (`configureAppCheck` in `MainActivity`), `ThinkingLevel.LOW/MINIMAL` failover, and explicit consent toggle; requires online device check. |
| Web Search (`ACTION_WEB_SEARCH`), Google Maps Navigation (`geo:`/`google.navigation:`), Clock Alarms | `IMPLEMENTED BUT NOT DEVICE-VERIFIED` | Uses real Android Intents with browser fallbacks; requires physical device target apps. |
| Microphone (`RECORD_AUDIO`), Foreground Mic, Notifications & Notification Listener | `REQUIRES USER PERMISSION` | Requested explicitly when activating voice, wake-word, or alerts; degrades gracefully when denied. |
| Gmail API Read-Only OAuth Integration | `REQUIRES EXTERNAL CONFIGURATION` | Awaits external Google Cloud OAuth Client ID; never asks for Gmail password. |
| Silent System Toggles (Wi-Fi/Brightness/Silent WhatsApp Send) | `UNSUPPORTED` | Android restricts unprivileged apps from silent system toggles or silent WhatsApp sends; JARVIS transparently opens Android Settings or Confirmation Dialogs instead. |
