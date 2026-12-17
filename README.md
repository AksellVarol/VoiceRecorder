# VoiceRecorder

Personal Android voice recorder (Kotlin, no third-party runtime dependencies).

- Long-press a volume key to start recording, even while the phone is locked.
- Long-press the same key to stop and save; the opposite key cancels.
- Short volume presses keep working normally.
- Glowing edge light around the screen while recording (instead of vibration).
- Recordings auto-save into a folder you choose in the app.
- Persian/English, light/dark theme.
- AAC 128 kbps, 44.1 kHz, `.m4a`.

Setup and caveats: see [README-fa.md](README-fa.md).
Build: `./gradlew testDebugUnitTest assembleDebug` (JDK 17+, Android SDK 34).
