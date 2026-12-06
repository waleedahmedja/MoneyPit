# Contributing to Money Pit

Thank you for wanting to help! Whether you fix a typo or add a feature, it is welcome.
Please read the Code of Conduct first.

## Ways to help

- **Report a bug.** Open an issue with what you did, what you expected and what happened.
  Your phone model and Android version help a lot. **Never include real financial details or
  real backup files**; made-up numbers are perfect.
- **Suggest an idea.** Open an issue and describe the problem it would solve. Money Pit is
  intentionally small, private and offline, so ideas that keep it that way fit best.
- **Fix something.** Pick an issue (the ones labelled "good first issue" are a gentle start),
  say you are working on it, then send a pull request.
- **Improve the docs.** Clearer words are as valuable as new code.

## Setting up

1. Fork the repository and clone your fork.
2. Open the folder in **Android Studio** (a recent stable version) and let Gradle sync.
3. Run the app on an emulator or a phone (minimum Android 8.0, API 26).
4. Run the tests before and after your change:

```
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest    # needs an emulator or a phone
```

On Windows use `.\gradlew` instead of `./gradlew`.

## How the code is organised

- `domain/` holds the rules (money, months, charity, insights). It is plain Kotlin with no
  Android code, so it is fast to test. If you change a rule, change it here and add a test.
- `data/` holds the database, the repositories, and backup and restore.
- `preferences/` holds the small settings (theme, currency, ...).
- `ui/` holds the screens, one folder per feature, with the colours in `ui/theme/Palette.kt`.
- `navigation/` says which screen leads to which.

The file [EXPLAIN.md](EXPLAIN.md) explains the whole codebase step by step.

## Ground rules

- **Free and offline.** No paid services, accounts, cloud sync, analytics, ads or tracking, and
  no internet permission. A test fails if one is added.
- **Money is exact.** Use `BigDecimal` and the helpers in `domain/Money.kt`, never `Float` or
  `Double`. Round only when showing a number.
- **Never lose a person's data.** No destructive database migrations: every schema change needs
  a real `Migration` and the updated schema file in `app/schemas/`.
- **Keep it simple.** Only add what is needed for correctness or what the project has agreed on.

## Style

- Write comments for a beginner. Explain **why**, not only what.
- Colours come from the theme (`Palette`, `MaterialTheme`), never as raw hex values in screens.
- Keep tap targets at least 48 dp so they are easy to hit, and give icon buttons a label.
- Keep functions small and give things clear names.

## Pull request checklist

- The project builds and the tests pass.
- New behaviour has a test where possible (rules and calculations especially).
- The change is described in the pull request: what, why, and how you checked it.
- Screenshots are included for any visual change (light and dark mode if possible), using
  made-up data.
- You have added a line to CHANGELOG.md under "Unreleased".
- No signing keys, passwords, `local.properties` or personal data are included.

## Commit messages

Short and clear, in the present tense: "Fix donation date after changing the month".

## Licence

By contributing you agree that your work is released under the MIT License.
