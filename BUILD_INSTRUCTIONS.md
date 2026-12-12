# BUILD_INSTRUCTIONS.md

## Prerequisites (₹0 Stack)

- **JDK**: 17 (Temurin or OpenJDK)
- **Android SDK**: Compile SDK 36, Min SDK 26 (Android 8.0+), Target SDK 36
- **Gradle**: Included Gradle Wrapper (`./gradlew`)

## Build & Test Commands

```bash
# Run all Unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# Build installable Debug APK
./gradlew :app:assembleDebug
```

Generated APK location:
`app/build/outputs/apk/debug/app-debug.apk`

## Building & Downloading APK Using Only an Android Smartphone

1. Export this project ZIP from AI Studio (`Settings -> Export as ZIP`) or push to a branch in `https://github.com/vipin77h/JARVIS-Android-`.
2. Ensure `.github/workflows/android-debug-apk.yml` is present in the repository.
3. Open your GitHub repository in your mobile browser → **Actions** → **Android Debug APK** → **Run workflow** (or push to `main`).
4. Once green, scroll to **Artifacts** and download **`jarvis-debug-apk`** directly on your phone.
5. Extract the ZIP and tap `app-debug.apk` to install.

## Safe Sync to Existing Private GitHub Repository

To avoid overwriting existing files in `https://github.com/vipin77h/JARVIS-Android-`:
1. Pull/inspect the existing `main` branch first.
2. Push this project to a feature branch (e.g. `feat/jarvis-v1`) and review the diff before merging.
