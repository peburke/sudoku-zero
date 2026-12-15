# Validation record

Date: December 10, 2026

- `assembleDebug`: passed. Installable debug APK generated.
- `bundleRelease`: passed, including R8 optimization and release vital lint. The resulting AAB is unsigned; it must be rebuilt with the publisher's upload key.
- `lintDebug`: passed with 0 errors and 12 warnings. Warnings concern newer available SDK/tooling, the themed launcher icon, resource qualifiers, and English-only UI strings. These are not suppressed by a baseline.
- Standalone engine/model harness: 8,832 checks passed across 105 puzzles. Checked valid solutions, uniqueness, seeded reproducibility, fixed clues, notes, undo, hint behavior, and completion detection.
- Installed and cold-launched successfully on the Android 16.1 phone emulator.
- Emulator interaction checks passed: notes, undo, duplicate highlighting, saved notes after force-stop/relaunch, hint confirmation, and persisted hint count/value. See `tests/emulator-results.txt`. The test was resumed at the hint dialog after correcting a case-sensitive selector; the app did not require changes.
- Actual emulator screenshots: `store/screenshot-01.png` and `store/screenshot-02.png`.

Remaining pre-publication work: finalize app identity and signing, host the customized privacy policy, supply support details, test a signed release on physical devices and Android 8, check TalkBack/large-font/rotation behavior, and complete Play Console testing and review. No Play Store publication or approval is claimed.

## Version 1.1.0

- Added theme and auto-entry preferences, wrong-answer rejection with three 300 ms pulses separated by 300 ms gaps, and number availability tracking.
- Debug APK and optimized unsigned release bundle build successfully; Android lint reports 0 errors and 14 warnings.
- Engine/model suite passes 8,849 checks, including wrong-entry clearing, unchanged peer notes on rejection, automatic/manual entry, fixed-clue protection, completed-digit rejection and re-enabling after erase/undo.
- Screen recording verifies exactly three red pulses for a wrong answer.
- Settings and gameplay emulator results are recorded in `tests/settings-results.txt`.
- Version code 2, version name 1.1.0. Same application ID and debug signer as the earlier APK.

## Version 1.1.1

- Auto entry now selects its number from either the keypad or a filled board cell, including starting clues and player-entered answers. Filled cells are not overwritten by an auto-entry tap.
- Added regression checks for selecting clues and entered numbers, entering the selected digit in an empty cell, unchanged board/undo history on selection, notes mode, manual mode, and exhausted digits remaining unselectable.
- Engine/model suite: 8,858 checks passed. This incremental change was verified through the model tests and Android build/lint; the emulator suite was not rerun for this version.

## Version 1.1.2

- Auto entry advances in numerical order to the next unfinished digit, wraps after 9, skips completed digits, and clears the active digit once none remain.
- Board match highlighting follows the chosen keypad digit rather than the value of the selected cell.
- Engine/model suite: 8,869 checks passed, including advancement, wrapping/skipping, ninth placement, hint completion, undo availability, and keypad selection with a different/no selected cell.
- Verification for this increment uses model regression tests and Android builds/lint; the emulator suite was not rerun.

## Version 1.1.3

- Clear the old cell selection when Auto entry advances, removing its selected-cell and peer highlights. Only the newly chosen digit retains match highlighting.
- Strengthened regression assertions for ninth placement, hint completion, finished puzzles, and preserving selection when no advance occurs. All 8,869 model/engine checks passed.
- This increment was checked with model tests and Android builds/lint; no new emulator run.
