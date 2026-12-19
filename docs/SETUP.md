# Setup (Phase 0)

Flutter could not be installed in the assistant's workspace (network allowlist), so the
Phase 0 code was written by hand and has **not been compiled or tested yet**.
Run these once on your computer:

```
cd app
flutter create --platforms=android --org com.mhbaji --project-name stike_nyong .
flutter pub get
flutter analyze
flutter test
flutter run
```

Notes:
- `flutter create .` adds the `android/` folder. If it replaces `lib/main.dart` or
  `test/widget_test.dart` with its template, tell the assistant (or restore them from git).
- Landscape lock is also set in `android/app/src/main/AndroidManifest.xml`
  (`android:screenOrientation="sensorLandscape"` on the main activity); the assistant adds this
  after `flutter create` has generated the file.
- Application id: `com.mhbaji.stike_nyong` (change `--org` above if you prefer another).
