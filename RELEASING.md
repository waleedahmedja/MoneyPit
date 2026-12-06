# Releasing Money Pit

How to produce a signed release build and publish it. Checked against Google's published policies in
November 2026; these change every year, so re-check the links before you publish.

## 0. Before you build
- [ ] All unit tests pass: `./gradlew testDebugUnitTest` (on Windows: `.\gradlew testDebugUnitTest`)
- [ ] All instrumented and UI tests pass on an emulator or phone: `./gradlew connectedDebugAndroidTest`
- [ ] `QA_CHECKLIST.md` completed on a real phone
- [ ] `versionName` and `versionCode` set in `app/build.gradle.kts` (raise `versionCode` by 1 for every release) and `CHANGELOG.md` has a matching `## [versionName]` section (a unit test checks this)
- [ ] `app/schemas/` (Room's exported database schemas) is committed

## 1. Create your signing key (once)
Every update you ever publish must be signed with the SAME key. **If you lose this key or its passwords, you can never update the app for people who already installed it.** Back it up somewhere safe and private (for example a password manager plus an offline copy).

```
keytool -genkeypair -v -keystore moneypit-release.jks -alias moneypit -keyalg RSA -keysize 4096 -validity 10000
```
`keytool` comes with the JDK that Android Studio bundles (Android Studio > Settings > Build Tools > Gradle shows the JDK folder; look in its `bin`).

Keep `moneypit-release.jks` **outside** the repository if you can. Then copy `keystore.properties.example` to `keystore.properties` and fill it in:
```
storeFile=../moneypit-release.jks
storePassword=...
keyAlias=moneypit
keyPassword=...
```
`keystore.properties`, `*.jks` and `*.keystore` are in `.gitignore`. **Never commit them, never paste them into an issue or a chat.** A unit test fails if they are ever missing from `.gitignore`.

## 2. Build
```
./gradlew assembleRelease      # an APK you can install directly (GitHub, friends)
./gradlew bundleRelease        # an .aab bundle (what Google Play wants)
```
Results: `app/build/outputs/apk/release/app-release.apk` and `app/build/outputs/bundle/release/app-release.aab`.
Without `keystore.properties` the APK is built **unsigned** (`app-release-unsigned.apk`); phones will refuse to install it.

Release builds turn on code shrinking (R8) and resource shrinking, which can break things that work in debug builds. So:

## 3. Smoke-test the RELEASE build (do not skip)
Install it (`adb install -r app-release.apk`, or copy it to the phone) and check:
1. It launches, onboarding works, add an expense, switch theme
2. **Settings > Backup > Export backup, then Restore backup** from that file (this is the part most likely to break under shrinking)
3. About > Privacy Policy opens
4. `apksigner verify --print-certs app-release.apk` (in Android SDK `build-tools`) reports your certificate

## 4. Publish on GitHub (free)
1. Commit and push everything. `git tag v1.0.0 && git push origin v1.0.0`
2. GitHub > Releases > Draft a new release, choose the tag, paste the matching section of `CHANGELOG.md`
3. Attach `app-release.apk` and its checksum: PowerShell `Get-FileHash app-release.apk -Algorithm SHA256`, Linux/macOS `sha256sum app-release.apk`. Paste the checksum into the release notes so people can verify the download.
4. Tell people how to install (see "Install" in `README.md`).

### Android's developer verification (affects APKs shared outside Google Play)
Google is rolling out identity verification for developers whose apps are installed on certified Android devices, including apps installed from outside the Play Store. It was enforced from 30 September 2026 in Brazil, Indonesia, Singapore and Thailand, with a global expansion planned for 2027. Details and the lighter-weight account types for hobbyists change often: read https://developer.android.com/developer-verification before you share APKs widely, and register your app (package `com.waleedahmedja.moneypit`) and signing key if required.

## 5. Publish on Google Play (NOT free to start)
Publishing the **app** is free; having a Play developer account is not:
- Google charges a one-time registration fee for a developer account (it was US$25 when this was written; check the current amount), and requires identity verification.
- New personal accounts may have to run a closed test with a minimum number of testers for a minimum number of days before production release. Check Play Console for the current rules.
- **Target API level:** since 31 August 2026, new apps and updates on Play must target **Android 16 (API 36)**. This project currently targets API 35, which is fine for GitHub/sideloaded APKs but **not accepted by Google Play**. Before a Play release:
  1. Update Android Studio, and use *Tools > AGP Upgrade Assistant* to move the Android Gradle Plugin to a version that supports API 36.
  2. In `app/build.gradle.kts` set `compileSdk = 36` and `targetSdk = 36`; update library versions in `gradle/libs.versions.toml` if the build asks for it.
  3. Re-run every test and the whole QA checklist. API 36 changes some system behaviour (for example predictive back is always on; Money Pit uses Navigation Compose and `BackHandler`, which are compatible, but verify it).
- You need a **public privacy policy URL**. Use the copy of `PRIVACY.md` on GitHub (or GitHub Pages).
- Data safety form: Money Pit collects no data, shares no data, and has no internet permission. Backup files are created only by the user and are not encrypted (say so honestly).
- Store listing needs: a 512x512 icon (export the launcher icon), a 1024x500 feature graphic, at least 2 phone screenshots, a short and a full description, and a content rating questionnaire.

## 6. What must never be committed
Signing keys (`*.jks`, `*.keystore`), `keystore.properties`, `local.properties`, passwords, real backup files, and screenshots of real financial data.
