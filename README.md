# Number Slide

A classic numbered sliding puzzle for Android, written in Kotlin with Jetpack Compose.

## Features
- 3×3, 4×4 (default) and 5×5 boards with numbered tiles
- Every shuffle is guaranteed solvable
- Tap any tile in the empty cell's row or column to slide the whole line, or swipe
- Move counter and timer (starts on your first move, pauses when the app is in the background)
- Tiles light up when they're in their home spot
- Win screen with your result, and a best score (fewest moves, then fastest time) for each size
- Your current game is saved if you leave the app

Requires Android 7.0 (API 24) or newer.

## Build
**Android Studio:** File > Open, pick this folder, let Gradle sync, then Run ▶ on a phone or emulator.

**Command line** (Android SDK installed, `ANDROID_HOME` set):
```
./gradlew assembleDebug        # APK at app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # puzzle logic tests
```

**GitHub:** pushing to `main` runs `.github/workflows/build.yml`, which builds the APK and attaches it to the run as an artifact.

## Install the APK on a phone
Copy `app-debug.apk` to the phone and open it. Android will ask you to allow installs from that app (Files, Chrome, etc.) the first time.
