# Sudoku Zero · Google Play release

Version 1.3.0, code 9. Android 8 or later, target API 36. The signed Android App Bundle is play-release/SudokuZero.aab. The raw Gradle build output is unsigned.

## First upload

1. Open [Google Play Console](https://play.google.com/console/) in your developer account. Create Sudoku Zero as a game, select English and choose your pricing. The suggested category is Puzzle. Confirm the application ID ca.pburke.sudokuzero before the first upload. Google determines whether the ID is available. It cannot be changed for an existing listing.
2. Start an internal test, enroll in Play App Signing with a Google-generated app signing key and upload SudokuZero.aab. Keep upload-certificate.pem for reference. The certificate is public. Never upload your private upload key as a listing asset.
3. Use listing.md, icon-512.png, feature-graphic.png and phone-01.png through phone-04.png. Supply your public support email. Use [the published privacy policy](https://sites.google.com/view/sudokuzero/home) in Play Console. The app includes privacy information under Privacy.
4. Complete app content, target audience, content rating, Data safety and distribution settings. This build has no ads, account, purchases, restricted areas, analytics, data collection or sharing. Progress, preferences and stats stay in app storage. Check these answers if you change the app.
5. Test the Play-delivered build and review the pre-launch report. The sideloaded debug app and Play installation have different signatures. Use a separate test device or profile to keep your local progress. Uninstalling erases local saves.
6. Follow your account's production access requirements. Personal accounts created after November 13, 2023 generally require at least 12 continuously opted-in closed testers for 14 days before applying for production access. Internal testing does not count toward that test.

## Protect the upload key

The upload key is in %LOCALAPPDATA%/SudokuZero/Signing/upload.p12. Its random password is protected by Windows DPAPI in password.dpapi and tied to this user profile. Back up the private key securely and keep its password separately in a password manager. Copying the encrypted password file alone will not make it portable. To create a portable backup with a new password, run scripts/backup-upload-key.ps1 in your own interactive PowerShell window. Keep it outside the project.

## Rebuild on this PC

Increment versionCode and versionName in app/build.gradle for future uploads. Use Android Studio's bundled JDK. Leave keystore.properties absent when using the separate signing script.

```powershell
$env:JAVA_HOME = 'C:/Program Files/Android/Android Studio1/jbr'
./gradlew.bat assembleRelease bundleRelease lintRelease
./scripts/sign-release.ps1
./gradlew.bat -I scripts/validate-bundle.gradle :app:validatePlayBundle
```

The signing script reuses the existing key. Keep the same key for updates. The release folder contains public assets and the bundle. No upload or publication has been performed.

[Signing](https://developer.android.com/studio/publish/app-signing) · [Privacy](https://support.google.com/googleplay/android-developer/answer/10144311) · [Testing](https://support.google.com/googleplay/android-developer/answer/14151465) · [Graphics](https://support.google.com/googleplay/android-developer/answer/9866151)
