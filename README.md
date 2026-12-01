# Block Puzzle (Kotlin + Jetpack Compose)

Native Android rebuild of the web version (kept in `legacy-web/`).

- `Engine.kt` – pure rules: lines, fits, progressive difficulty, fair piece sets (unit-tested)
- `GameController.kt` – state, drag & drop with snapping, clears, effects, scoring, persistence
- `GameUi.kt` – Compose UI + Canvas rendering (board, blocks, particles, rings, flash, shake)
- `Sound.kt` – synthesised sound effects played through SoundPool (louder pop for bigger clears)
- `Haptics.kt` – VibrationEffect haptics (stronger for bigger clears)

## Build
Push to GitHub (`main`) → Actions builds & tests → download `block-puzzle-apk` artifact.
Locally: `gradle testDebugUnitTest assembleDebug` (Gradle 8.7, JDK 17, Android SDK 34), or open in Android Studio.
