# Block Puzzle (Kotlin + Jetpack Compose)

Native Android rebuild of the web version (kept in `legacy-web/`).

- `Engine.kt` – pure rules: lines, fits, progressive difficulty, fair piece sets (unit-tested)
- `GameController.kt` – state, drag & drop with snapping, clears, effects, scoring, persistence
- `GameUi.kt` – Compose UI: splash, home, board, tray, settings, game over
- `Sound.kt` – synthesised sound effects played through SoundPool (louder pop for bigger clears)
- `BlockArt.kt` – glossy 3D block sprites (painted once, stamped per frame)
- `Icons.kt` – unified vector icon set (no emojis)

## Build
Push to GitHub (`main`) → Actions builds & tests → download `block-puzzle-apk` artifact.
Locally: `gradle testDebugUnitTest assembleDebug` (Gradle 8.7, JDK 17, Android SDK 34), or open in Android Studio.
