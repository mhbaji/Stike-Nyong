# Setup (Android Studio)

Native Android: Kotlin + Jetpack Compose.

1. Open Android Studio → **Open** → pick the repository root (`Remote Control Mainan Mobil`).
2. Let Gradle sync (it downloads Gradle 8.9 and the dependencies; needs internet the first time).
   If Android Studio offers to upgrade the Android Gradle Plugin or Kotlin, you may accept.
3. Pick a phone or emulator (Android 8.0 / API 26 or newer) and press **Run**.
4. Expected result: landscape, full screen, English text, grey "Disconnected" dot.
   Switching the phone to Indonesian does **not** change the app (English is the default);
   language selection arrives in Phase 7.

The code was written without compiling it (the assistant's workspace has no Android SDK).
If Gradle sync or the build shows errors, send them over and they will be fixed.

Application id: `com.mhbaji.stikenyong`
