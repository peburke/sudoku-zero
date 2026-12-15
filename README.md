# Sudoku Zero

[GNU GPL v3.0](LICENSE) · Android 8.0+ · Java

An offline, native Android Sudoku app with a calm cream-and-green interface. Built in Java with Android platform widgets; no third-party runtime SDKs, ads, analytics, accounts, network permission, or native libraries.

## Features
- Random puzzles with exactly one solution, checked during generation on a background worker.
- Easy, Medium and Hard clue-density presets (42, 34 and approximately 28 starting clues). These are not technique-based difficulty ratings; uniqueness can prevent reaching the requested clue count.
- Pencil notes, automatic peer-note removal, erase, 100-move session undo and hints.
- Settings for light/dark mode and automatic number entry, remembered between sessions.
- Incorrect answers are cleared with three soft red screen pulses. Pencil notes are not checked.
- Completed digits (nine placed, including clues) are greyed out and unavailable; erase/undo re-enables them.
- Saved puzzle, timer that pauses in the background, completion count and best unassisted time per level.
- Scrollable layout for small screens, tablet width cap, screen-reader labels for every square.
- Android 8.0 and later; target/compile SDK 36. English interface.

## Build
Open this directory in Android Studio and allow Gradle sync. Use Android Studio's bundled JDK 25 (this project was built with Android Gradle Plugin 9.4.1 and Gradle 9.6.0). Install SDK platform 36 if needed. `local.properties` is machine-specific and excluded from version control.

```powershell
$env:JAVA_HOME = 'C:/Program Files/Android/Android Studio1/jbr'
./gradlew.bat assembleDebug bundleRelease lintDebug
```

Install `app/build/outputs/apk/debug/app-debug.apk` for testing. The release bundle is at `app/build/outputs/bundle/release/app-release.aab`. Without `keystore.properties`, that bundle is **unsigned and cannot be uploaded yet**.

## Engine tests
```powershell
./scripts/test-engine.ps1
```

The standalone test harness checks 105 seeds across all three levels for validity, uniqueness and reproducibility, plus essential editing behavior. Android lint and emulator/device checks are separate from these engine tests. See `VALIDATION.md` for the recorded verification and remaining release checks.

## Publish

Follow [RELEASE.md](RELEASE.md) for release instructions. The signed bundle in `play-release/`, private signing keys and local configuration stay outside Git. The display name is Sudoku Zero. The application ID is `ca.pburke.sudokuzero`.

## Project map
- `app/src/main/java/ca/pburke/sudokuzero/Sudoku.java`: puzzle generation and solver.
- `Game.java`: editing and undo model.
- `MainActivity.java`: Android UI, saved state and local statistics.
- `store/`: listing, [privacy policy](https://sites.google.com/view/sudokuzero/home) and artwork.

Undo history resets when the activity is recreated. No cloud sync, monetization, localization or online leaderboard is included.

## Version 1.1.0 controls
Open **Settings** at the top right to switch dark mode or auto entry on/off. With auto entry on, choose a number from the keypad or any filled board cell (including starting clues), then tap empty cells to place it. Tapping a filled cell only selects its number; it never overwrites that cell. Digits already placed nine times remain unavailable from the board too. With auto entry off, select a cell and then a number as before. The chosen digit is highlighted. In Notes mode, auto entry toggles pencil marks instead of placing an answer. Incorrect answers are checked against the unique solution, not only against row/column conflicts.

The APK uses the same package and debug signing key as version 1.0.0, so installing it over that test build preserves saved puzzles and statistics. The current release is 1.3.0 (version code 9).

Auto entry advances to the next unfinished digit after the ninth placement, skipping completed digits and wrapping from 9 to 1. Selecting a keypad number highlights its matches across the board even when a different cell is selected.

When Auto entry advances, the previous cell selection and its row/column/box highlights are cleared so only the new number remains highlighted.

## License

Copyright © 2026 Peter Burke.

Sudoku Zero is free software. You may redistribute and modify it under the [GNU General Public License, version 3 only](LICENSE) (`GPL-3.0-only`). It comes without warranty. Third-party components, including the Gradle Wrapper, retain their own licenses.
