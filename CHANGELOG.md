# Changelog
## 0.1.1 — 2026-12-17
- BUGFIX: volume keys did nothing. accessibility_service_config.xml was
  missing android:canRequestFilterKeyEvents="true", so Android ignored
  flagRequestFilterKeyEvents and onKeyEvent was never called.
- Key filtering also requested programmatically in onServiceConnected.
- Trampoline activity stays visible until recording actually starts
  (microphone is while-in-use on Android 14+); it finished immediately before.
- RecorderService calls startForeground before opening the microphone,
  checks mic permission, cleans up and shows the real error on failure.
- Long-press tracking extracted to KeyPressTracker with unit tests.
- After updating, turn the accessibility service off and on once.
  Do NOT bind Samsung accessibility shortcuts (side+volume up,
  volume up+down) to this service: they toggle the service off.
## 0.1.0 — 2026-12-17
- First version: volume-key long-press recording while locked, opposite-key cancel,
  edge light instead of vibration, chosen save folder, FA/EN, light/dark theme,
  recordings list with play/share/delete, unit tests, GitHub Actions build.
