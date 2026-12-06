# PROJECT STATUS

**Project:** Money Pit (`com.waleedahmedja.moneypit`), minSdk 26, compileSdk/targetSdk 35
**Version:** 1.0.0 (final build; feature-complete)
**Last updated:** final version (22 November 2026)

## Final status in plain words
- **Done:** every feature in the specification is implemented, and the documentation is complete (README, PRIVACY, TERMS, SECURITY, CODE_OF_CONDUCT, CONTRIBUTING, EXPLAIN, RELEASING, QA_CHECKLIST, BACKUP_FORMAT, CHANGELOG).
- **Checked here:** static checks on all source files (imports, resources, brackets, signatures, links, diagrams). The owner has built and run earlier versions of the app successfully.
- **Not yet checked by anyone:** the automated tests have never been run (a Windows environment problem on the owner's PC stops Gradle's test runner), and the release APK has never been built. Do these before publishing: run the tests, work through `QA_CHECKLIST.md`, build the release APK and test Export and Restore on it (`RELEASING.md`).
- **Google Play:** needs `targetSdk` 36 first (see `RELEASING.md`). Sharing the APK on GitHub works as is.

## Completion levels (honest)
| Item | Implemented | Compiled | Unit tested | Device tested |
|---|---|---|---|---|
| Stage 1 foundation | yes | yes (owner build) | n/a | yes (owner: runs smoothly) |
| Stage 2 database/prefs | yes | yes (owner build) | MoneyTest: owner did not report results | DB tests: owner did not report results |
| Stage 3 transactions | yes | yes (owner build; unit-test sources compiled) | Could not run on owner PC (Windows env problem, see Known issues) | not run yet; owner confirms app works |
| Stage 11 Release prep | yes | NOT YET | Release hygiene tests (signing secrets, changelog, licences, backup exclusion): written, NOT YET RUN | release APK NOT YET built or tested |
| Stage 10 QA and polish | yes | NOT YET (owner has not reported) | ContrastTest + extra CharityInputTest cases: written, NOT YET RUN | UserJourneyTest (12 journeys): written, NOT YET RUN |
| Stage 9 Onboarding/settings/legal | yes | NOT YET (owner has not reported) | SupportedCurrenciesTest, LegalTextParserTest, ReleaseContentTest: written, NOT YET RUN | UI NOT YET verified |
| Stage 8 Backup/restore | yes | NOT YET (owner has not reported) | BackupCodecTest: written, NOT YET RUN | BackupServiceTest: written, NOT YET RUN; export/restore UI NOT YET verified |
| Stage 7 Insights | yes | NOT YET (owner has not reported) | InsightsCalculatorTest, MoneyCompactTest: written, NOT YET RUN | UI NOT YET verified |
| Stage 6 Charity tracker | yes | NOT YET (owner has not reported) | CharityInputTest: written, NOT YET RUN | CharityRepositoryTest: written, NOT YET RUN; UI NOT YET verified |
| Stage 5 Home dashboard | yes | NOT YET (owner has not reported) | CharityMathTest: written, NOT YET RUN | CharityProgressTest: written, NOT YET RUN; UI NOT YET verified |
| Stage 4 categories + Activity | yes | NOT YET (owner has not reported) | ActivityFilterTest, SelectedMonthStoreTest: written, NOT YET RUN | CategoryRepositoryTest: written, NOT YET RUN; UI NOT YET verified |

The code is written without an Android SDK; the owner's Android Studio build is the verification. Stage 3 is unverified until the owner reports.

## Completed
- Gradle project (AGP 8.7.3, Kotlin 2.0.21, KSP, Compose BOM 2024.12.01, Room 2.6.1, Gradle 8.9). Versions in `gradle/libs.versions.toml`.
- Theme (dark/light/system) from spec tokens; typography with tabular numbers.
- Bottom navigation (Home, Activity, Insights, Settings). Screens other than Settings are honest placeholders.
- Splash (androidx splashscreen) held only until settings are read. Adaptive icon incl. monochrome layer.
- Settings: Appearance (persisted) and minimal About.
- Room v1 with 5 entities, 3 DAOs, seeded default categories, empty migration list (no destructive migrations).
- Repositories: Transaction, Category, Charity (month creation + donations only).
- DataStore preferences: theme, currency, incomeTracking, charityEnabled, onboardingComplete.
- `Money` object: parse, validate, exact sum, display rounding, formatting.
- Manifest has NO internet permission and allowBackup=false.

## Documentation alignment (final)
Documentation follows the same layout and tone as the owner's Score247 project: README with banner, badges, feature table and Mermaid diagrams; plain-English `PRIVACY.md` and `TERMS.md` (the in-app copies are generated from them and a test keeps the wording identical); `SECURITY.md`, `CODE_OF_CONDUCT.md`, `CONTRIBUTING.md`, and `EXPLAIN.md` (a file-by-file guide with a test-style completeness check at build time of the document). The unused Stage 1 placeholder screen was removed. Money Pit keeps the project at the repository root (Score247 uses a version folder).

## Stage 11 additions (release preparation)
- Version 1.0.0 (versionCode 1). `CHANGELOG.md` has a `[1.0.0]` section (a unit test requires one for whatever versionName is built).
- Release signing is optional and secret-free: `app/build.gradle.kts` reads `keystore.properties` (git-ignored; template in `keystore.properties.example`). No file = unsigned release APK. A test fails if signing files are not git-ignored, are present in the project, or a password is hard-coded.
- R8/resource shrinking stay ON for release. `proguard-rules.pro` adds insurance rules for the backup file models and enums, because a shrinker problem would show up only in the release build. **The release APK has not been built or run by me.** Smoke-test it (RELEASING.md step 3), especially export and restore.
- Android automatic backup AND phone-to-phone transfer are switched off (`allowBackup=false` plus `res/xml/data_extraction_rules.xml`). The Privacy Policy (and `PRIVACY.md`, kept identical) now says exactly that.
- A test requires every shipped library to be acknowledged on the licence screen, so a future dependency cannot be added silently. All 16 shipped libraries are Apache-2.0; Money Pit is MIT; no fonts or other assets are bundled.
- Docs: `RELEASING.md` (signing key, building, verifying, GitHub release, Google Play), README install/limitations/screenshots section, `docs/screenshots/README.md`, `.github` issue templates (with a "do not post financial data" warning), `.gitattributes`.
- Real screenshots are NOT included (they must come from a running app); the README table is commented out until you add them.

### Facts checked in November 2026 (they change; re-check before publishing)
- **Google Play now requires new apps and updates to target Android 16 (API 36)** (deadline 31 Aug 2026; the extension to 1 Nov 2026 has also passed). This project targets API 35, so it is fine for GitHub/sideloaded APKs but **cannot be published on Google Play until `compileSdk`/`targetSdk` are raised to 36**, which needs a newer Android Gradle Plugin. I did not do this blind: it needs your Android Studio's upgrade assistant and a full re-test. Steps are in RELEASING.md.
- **Android developer verification** (identity checks for apps installed on certified devices, including sideloaded APKs) has been enforced since 30 Sep 2026 in Brazil, Indonesia, Singapore and Thailand and expands globally in 2027. It will matter for sharing a GitHub APK in Pakistan; see RELEASING.md for the link.
- A Google Play developer account has a one-time registration fee and identity verification (amount not re-checked), so publishing there is not free.

## Version 1.0.0 acceptance criteria (specification section 22)
Legend: **Built** = the code exists. **Auto-tested** = an automated test is written for it (none have been run by me; the owner's machine has not yet run any test). **Needs you** = only a person with the app on a phone can confirm it.
| Area | Criterion | Built | Auto-tested (written) | Needs you |
|---|---|---|---|---|
| Core | Builds; launches on API 26+; four tabs; Dark/Light/System; preferences persist; onboarding completes | yes | UserJourneyTest (onboarding, theme) | Run on an API 26 device/emulator |
| Transactions | Record expense; enable/disable income without deleting; blank description; no category; past/present/future dates; Planned label; edit/delete; correct totals; no float money | yes | TransactionMathTest, MoneyTest, TransactionRepositoryTest, UserJourneyTest | Manual pass |
| Categories | Defaults; custom; rename; delete safely; transactions kept; expense/income types | yes | CategoryRepositoryTest, UserJourneyTest | Manual pass |
| Charity | Manual basis; 5% default; change percentage; recalculation; separate donations; not in expenses; exceed target; independent months; new month copies, zero donations; reminders only; review without popups | yes | CharityMathTest, CharityInputTest, CharityRepositoryTest, CharityProgressTest, UserJourneyTest | Manual pass |
| Insights | Trend; categories; daily average; largest; income comparison; empty states; planned not counted | yes | InsightsCalculatorTest, MoneyCompactTest | Visual check on a phone |
| Backup | Export; restore; replace-only; recoverable snapshot; invalid rejected; failed restore keeps data; exact amounts | yes | BackupCodecTest, BackupServiceTest (includes a deliberately failed restore) | Export/restore with the real file picker, on the RELEASE build |
| Privacy | No account; offline; no analytics; no ads; no paid API; accurate policy; offline legal pages; MIT licence; README | yes | ReleaseContentTest | Read the policy once |
| Release | Release build can be generated | configured | none possible here | Build and smoke-test it (RELEASING.md) |

**Honest summary:** every criterion in the specification has an implementation. None of the automated tests have been executed on the owner's machine (blocked by a Windows environment variable problem), none of the code has been compiled by me, and the release build has never been built. Version 1.0.0 should be called released only after: all tests pass, QA_CHECKLIST.md is complete, and the release APK is smoke-tested.

## Stage 10 additions (quality pass)
**Checks run on the code (no Android SDK here, so none of this is a compile):** every project import resolves; package declarations match folders; every `R.string`/`R.drawable` reference exists; no duplicate string names; brackets balance in all 80+ Kotlin files; every named argument matches the real function/class signature; no missing imports of project types. All clean.

**Bugs found and fixed**
- Light theme (accessibility): the yellow `#E5B900` is only 1.9:1 on white, so every text button (Save, Cancel, Next, Edit), selected radio button, switch and chart bar was hard to read. The light theme now uses a dark gold (`#7F6400`, 4.9 to 5.6:1) for text and controls; the brand yellow is kept only for filled surfaces that carry dark text (add button, selected navigation pill).
- Secondary text was below AA in both themes (light `#777777`, dark on raised surfaces). Now `#6B6B6B` (light) and `#8E8E8E` (dark).
- After switching to a currency with fewer decimals (for example PKR to JPY), editing an existing transaction, donation or the charity amount refused to save even if the amount was untouched. An unchanged saved amount is now always accepted (and kept exactly); a changed amount is still validated.
- All colours moved to `ui/theme/Palette.kt` and `ContrastTest` fails if any text/background pair drops below WCAG AA (4.5:1) or any graphic below 3:1.

**Test infrastructure added**
- The app can now start on an in-memory database and a throw-away settings file (`AppContainer` and `PreferencesRepository` take their parts as parameters; `MoneyPitApplication.createContainer()` is overridable; `MoneyPitDatabase.buildInMemory`). `MoneyPitTestRunner` swaps in `TestMoneyPitApplication` for ALL instrumented tests, so UI tests can never touch real data.
- `UserJourneyTest` (Compose UI tests): onboarding; existing user skips onboarding; add an expense; enable and add income; edit; delete then undo (swipe); create a category; browse a previous month; charity target, donation and percentage change; month-end review; change theme; change currency without converting. Backup export/restore buttons are NOT UI-tested (they use the system file picker); `BackupServiceTest` covers the logic.
- New dependencies (test only): Compose `ui-test-junit4`, `ui-test-manifest`.
- These UI tests have never been run. Expect small adjustments on first run (swipe gesture timing, text matching on unusual device locales). Report failures and they will be fixed.

**Known limitations (deliberately not changed)**
- Day rollover: figures refresh when data changes or the app is reopened, not at midnight while the app stays open.
- Home, Activity and Insights watch the whole transaction table and filter in memory. Fine for thousands of records; revisit only if it ever feels slow.
- A backup export interrupted midway can leave a partial file at the chosen location (the app reports failure; nothing in the app changes).
- No predictive-back animation, no tablet-specific layout, no localisation beyond the device's number/date formats.
- Accessibility (TalkBack, large fonts) and small-screen layouts have not been tested on a device: use `QA_CHECKLIST.md`.

## Stage 9 additions
- Onboarding (3 steps): (1) currency (default PKR) and theme (default Dark), applied immediately; (2) optional monthly charity: switch, calculation amount (optional) and percentage (default 5%), with "Skip charity"; (3) a short "you're ready" orientation. Shown only for someone starting from nothing: if the app already holds records (for example after updating from an earlier build, or a restore) onboarding is skipped silently. The splash screen waits for this decision so nothing flashes.
- Settings now has: Appearance, Currency (37 display currencies, with an explicit "no conversion" note), Transactions (income tracking, categories), Charity (track-charity switch that hides/shows the Home card and keeps data; link to the Charity screen), Backup, About.
- About screen: name, version, tagline, description, "Built by waleedahmedja", GitHub repository, Report a bug and Request a feature (both open the GitHub issue tracker; links open only on tap; a friendly message if no app can open them), then Privacy Policy, Terms of Use, Open-source licences.
- Legal documents are plain text in `assets/legal/` and rendered by a tiny parser: they work with no internet. `PRIVACY.md` in the repo root must stay identical to `assets/legal/privacy_policy.txt` (a test enforces this). The Apache 2.0 text is the official verbatim licence text.
- Licences: Money Pit is MIT. All shipped dependencies (AndroidX, Compose, Material 3 and Material Icons, Room, DataStore, Kotlin, coroutines, kotlinx.serialization) are Apache 2.0. No fonts or other assets are bundled (system font). Re-verify at release time (Stage 11) if dependencies change.
- `ReleaseContentTest` guards the privacy promises: no INTERNET permission, `allowBackup=false`, no analytics/ads/tracking libraries in the build files, and the documents' key statements (including "NOT encrypted").
- Deliberate decision: the charity "Settings" entry opens the Charity screen (selected month's amount, percentage and donations) rather than duplicating those controls.
- Not yet done: Compose UI tests (planned for Stage 10), accessibility/contrast audit, a "restore from backup" shortcut inside onboarding.

## Stage 8 additions
- Settings > Backup: Export backup, Restore backup, Undo last restore (only shown once a snapshot exists). Uses Android's file picker (CreateDocument / OpenDocument): no storage permissions.
- File format documented in `BACKUP_FORMAT.md` (JSON, formatVersion 1, SHA-256 checksum, exact decimal strings, ISO dates). New dependency: `kotlinx-serialization-json` 1.7.3 plus its Kotlin plugin (Apache-2.0, official, reflection-free, strict parsing).
- `data/backup/`: `BackupModels` (file format + errors), `BackupCodec` (pure encode/decode/validation, unit tested), `BackupService` (read, snapshot, atomic restore), `BackupManager` (file picker I/O, 25 MB read cap).
- Restore = replace only: read + validate first, user sees counts and must confirm, a safety snapshot is written to private storage (newest 3 kept; no snapshot = no restore), then delete-all + insert-all inside ONE Room transaction (any failure rolls back), then settings applied. Only one backup/restore runs at a time (mutex).
- Settings restored: theme, currency, income tracking, charity enabled. The onboarding flag is never exported or restored.
- A new `BackupDao` (queries only, no schema change; database still v1).
- Backups are NOT encrypted. The checksum catches damage and accidental edits only. The Privacy Policy (Stage 9) must say this.
- Known limitation: a file picked from some cloud providers may be streamed lazily; if reading fails the user sees "couldn't be read" and nothing changes.
- Known limitation: settings live in DataStore (a separate store), so they cannot be inside the database transaction; if applying them fails after a successful data restore the user is told.

## Stage 7 additions
- Insights screen (`ui/insights/`), all figures calculated locally in `domain/InsightsCalculator.kt` (unit tested). Uses the shared selected month.
- Monthly spending trend: up to the last 6 months ending at the selected month, starting no earlier than the first month with spending (nothing invented before the user began). Bars drawn with plain layout (no chart library); tap a bar to jump to that month. Handles empty, one month, and very large values (compact labels like 12.3K, 1.5M).
- Spending by category for the selected month with share bars and percentages. Uncategorised spending is included in the total and mentioned in a note, never shown as a category.
- Daily average: current month = total / days elapsed including today; completed month = total / days in that month. Future days are never counted.
- Largest expense of the month (latest wins on a tie), tappable to edit.
- Income vs expenses comparison (only with income tracking on), with the "not your bank balance" note.
- Everything counts ACTUAL spending only: planned (future-dated) expenses and charity donations are excluded; planned amounts are mentioned in a note.
- Chart bar heights are drawing ratios only (no money maths in floating point).
- No database schema change (still v1).

## Stage 6 additions
- Charity screen (`ui/charity/`), opened by tapping the Home charity card. Shares the selected month with the other screens.
- Per-month settings: calculation amount (manual, independent of income/expenses) and percentage (default 5%, 0 to 100, up to 2 decimals). Target = amount x percentage / 100, exact. Editing a month never touches another month; recorded donations are never changed. Editing a month that has already ended asks for confirmation.
- Donations: add, edit, delete (with Undo). Separate table, never counted as expenses. Entry is never disabled after the target is reached. A donation's date must be in the viewed month and not in the future; it cannot be moved to another month (delete and re-add instead).
- Progress: target, donated, remaining or "given beyond your target", "Target reached", progress bar; zero target shows "Set amount" instead of dividing by zero.
- New month: opening Charity on the current month creates its record if missing; opening the app creates it only if an earlier month was tracked (copies amount and percentage, zero donations). Browsing past months never creates records; a past month with no record offers "Set up this month".
- Month-end review: a quiet banner on the Charity screen lists each past month awaiting review (no popups). The review dialog shows final amount, percentage, target, donated and the not-yet-given or extra amount, with an optional note, and the reminder that a shortfall is not a debt and is never carried forward. Completing saves a snapshot, at most once per month (repeat calls return the first snapshot). Changes after a review do not alter the snapshot.
- Home charity card is now tappable; `CharityInput` (validation) and `CharityMath` are unit tested.
- No database schema change (still v1).

## Stage 5 additions
- Home dashboard (`ui/home/`): app identity, shared month selector (same selected month as Activity), big "Total expenses" figure for the selected month, optional "Planned: X (not counted yet)" line, income summary card when income tracking is on (Income, Expenses, Difference with the note "Income minus expenses. Not your bank balance."), small charity card, 5 most recent transactions of the month with "View all" (jumps to Activity), add (+) button, month-empty state.
- "Total expenses" counts only expenses dated today or earlier. Planned (future-dated) expenses and all charity donations are excluded. Past months count everything in them.
- Charity card is read-only until Stage 6: shows donated vs target with a progress bar and remaining or extra, or "isn't set up for this month yet" when there is no record or the target is zero. Browsing never creates charity records. Tapping through to a Charity screen arrives in Stage 6.
- `CharityMath` (target = basis x percentage / 100, exact; remaining; extra; progress fraction with no divide-by-zero) and `CharityRepository.observeProgress` added early because Home needs them; Stage 6 builds on them.
- Very large totals shrink the font so the figure never wraps or overflows.

## Stage 4 additions
- Category manager (Settings > Categories): add custom categories (name, type Expense/Income/Both, icon from a fixed 20-icon set); edit custom categories; delete ANY category including defaults (confirmation shows how many transactions will become uncategorised; transactions are always kept).
- Default categories cannot be renamed/edited, only deleted. Deleted defaults do not come back (seeding happens only when the database is first created).
- Rules: names trimmed, max 30 chars, blank and case-insensitive duplicates rejected. A category cannot be narrowed to one type while transactions of the other type use it.
- Income-only categories and the type selector are hidden while income tracking is off.
- Activity: month navigation (back to the oldest month that has data, never into the future), date-grouped list (Today / Yesterday / weekday), search on descriptions, Expense/Income filter (only when income is on), category filter dropdown, empty-month and no-match states with Clear filters.
- Selected month is shared in memory via `SelectedMonthStore` (Home/Insights/Charity will use it); a fresh launch always starts on the current month.
- Dependency added: `material-icons-extended` (Apache-2.0, official, BOM-managed) for category icons. R8 strips unused icons in release builds.
- Pure list logic in `domain/ActivityFilter.kt` (unit tested). No database schema change (still v1).

## Stage 3 additions
- Full-screen add/edit form (`ui/transactions/`): Expense/Income selector (only when income tracking is on), amount (decimal keyboard, exact validation: invalid / too many decimals for the currency / not above zero), optional description, optional category chips (filtered to the selected type), date picker (past, today, future). Future dates show a Planned badge.
- Form input survives rotation and process death (SavedStateHandle).
- Edit: loads existing record; changing the date moves it to the other month.
- Delete: swipe row in Activity with Undo snackbar; Delete button in the form asks for confirmation (cannot offer Undo after leaving the screen).
- Undo restores the exact record; if its category was deleted meanwhile it is restored as uncategorised.
- Activity: plain list of all transactions (Stage 4 adds grouping, search, filters, month navigation, category manager).
- Settings: Track income switch (off hides income everywhere; income is never deleted).
- `TransactionMath`: planned vs actual classification and exact totals (used by Home/Insights later).
- Theme: all colour roles set explicitly (container, inverse, tint) so no default Material purple appears.
- Domain code uses the Room entity types directly (no separate model layer), by design for simplicity.

## Files (main)
`domain/Money.kt`; `data/db/{Converters,Entities,Daos,DefaultCategories,MoneyPitDatabase}.kt`;
`data/repository/{Transaction,Category,Charity}Repository.kt`; `preferences/{UserPreferences,PreferencesRepository}.kt`;
`AppContainer.kt`, `MoneyPitApplication.kt`, `MainActivity.kt`, `MainViewModel.kt`;
`navigation/{TopLevelDestination,MoneyPitRoot}.kt`; `ui/theme/*`, `ui/ScreenShell.kt`, `ui/{home,activity,insights,settings}/*`.
Tests: `app/src/test/.../MoneyTest.kt`, `app/src/androidTest/.../MoneyPitDatabaseTest.kt`.

## Decisions
- Money: BigDecimal in memory; canonical plain-string TEXT in Room and (later) JSON. Sum in Kotlin, never SQL SUM.
- Display rounding HALF_UP to currency fraction digits; stored values never rounded. Input with too many decimals is rejected, not rounded.
- Max 15 integer digits per amount.
- Dates: LocalDate ISO text; YearMonth ISO text.
- UUID string IDs; predefined categories have fixed IDs (`cat_*`).
- Transaction.categoryId FK ON DELETE SET NULL. Donation and review FKs to charity_months use RESTRICT.
- Pending charity review is derived: past month with no review row. One review per month (unique).
- Charity target is derived (basis x percentage / 100), not stored, until a review snapshots it.
- Planned (future-dated) expenses excluded from spent totals; shown separately (Stages 5/7).
- Version 0.x until release preparation.

## Known issues / risks
- OWNER PC: running unit tests fails with "Could not find or load main class ;C:\Users\...\PowerToys\DSCModules\;C:\Programming\Microsoft". The app and test code compile; the Gradle test JVM is being given a broken argument from a Windows environment variable (suspects: JDK_JAVA_OPTIONS, JAVA_TOOL_OPTIONS, _JAVA_OPTIONS). Not a code bug. Fix is in the chat instructions.
- Not yet compiled: expect possible small compile or version issues on first sync.
- Light theme secondary text (#777777) is borderline contrast on secondary surface; review in Stage 10.
- Gradle wrapper pinned to 8.9 (matches AGP 8.7.3). Newer Android Studio may offer upgrades; accept only if the build stays green.

## Remaining work
Stages 3 to 11 per the master specification.

## Next steps (all need the owner)
1. Fix the Gradle test-launch problem on the owner's PC (a Windows environment variable breaks the test JVM), then run unit tests, then instrumented/UI tests.
2. Work through `QA_CHECKLIST.md` on a real phone; report every bug.
3. Create the signing key and build + smoke-test the release APK (`RELEASING.md`).
4. Capture screenshots and add them to the README.
5. Decide where to publish. GitHub APK: ready after the steps above. Google Play: first raise targetSdk/compileSdk to 36 (see above).

## Manual test checklist (Stage 11)
1. Settings > About: version shows 1.0.0.
2. Build a release APK with your own key (RELEASING.md) and install it. Add data, then Export and Restore a backup on this release build.
3. Privacy Policy now mentions "automatic cloud backup and phone-to-phone data copying".
4. Run the whole unit-test suite (ReleaseContentTest now checks signing secrets, changelog, licences and backup exclusion).

## Manual test checklist (Stage 10)
1. Switch to the Light theme and look at Save/Cancel/Next/Edit buttons, radio buttons, switches, the progress bar on Home and the chart in Insights: all clearly readable now.
2. Add an expense with decimals (e.g. 12.50), switch currency to JPY, then edit that expense and save without touching the amount: it must save. Change the amount to 12.5 and it should be refused with a "whole numbers only" message.
3. Run ContrastTest, and then the whole unit-test suite.
4. Run the instrumented tests (UserJourneyTest included) on an emulator or phone and report the results.
5. Work through QA_CHECKLIST.md on your phone.

## Manual test checklist (Stage 9)
1. Fresh install (or clear app data): onboarding appears. Pick a currency and a theme; the theme changes immediately. Next.
2. Charity step: type a percentage of 101 or an amount like 12.345: Next is disabled with an error. Try "Skip charity", and separately set amount 100000 at 5% and finish. Finish: you land on Home.
3. With charity set up, Home's charity card shows the target; with Skip it is hidden (and returns under Settings > Charity > Track monthly charity).
4. Install this version over an older one that has data: onboarding must NOT appear.
5. Settings > Currency: pick USD: amounts show with $ and nothing is converted. Switch back to PKR.
6. Settings > About: version, links open the browser (try with airplane mode: the browser may show an offline page, the app itself is fine). Privacy Policy, Terms of Use and Open-source licences all open and scroll with airplane mode ON.
7. The Privacy Policy mentions backups are not encrypted. Back navigation works from every screen.
8. Run SupportedCurrenciesTest, LegalTextParserTest and ReleaseContentTest (unit) and report.

## Manual test checklist (Stage 8)
1. Add a few transactions, a custom category and a charity donation. Settings > Backup > Export backup: pick a location (e.g. Downloads). A "Backup saved" dialog appears. Find `MoneyPit_Backup_<date>.json` and open it in a text editor: it is readable JSON.
2. Make changes (delete a transaction, add another). Restore backup, pick the file: a confirmation shows the export time and counts; confirm. Your data returns to the backup state, and "Undo last restore" now appears.
3. Tap Undo last restore, confirm: you get your pre-restore data back.
4. Reject tests: restore a random file (a photo or text file), an empty file, and a copy of the backup where you edit an amount by hand: each shows a clear message and your data is unchanged.
5. Restore on a fresh install (or after clearing app data) of the same backup: all data and theme/currency return.
6. Rotate the device during the confirmation dialog. Turn on airplane mode and repeat export/restore: both still work.
7. Check categories you deleted and custom categories come back after restore.
8. Run BackupCodecTest (unit) and BackupServiceTest (instrumented) and report.

## Manual test checklist (Stage 7)
1. Open Insights with some expenses across 2+ months: the bar chart shows each month; the selected month is yellow. Tap another bar: the month changes (and Home/Activity follow).
2. Daily average: in the current month it equals total / today's day number. Check against a past month (total / days in that month).
3. Add an expense dated later this month: none of the figures change; a note says planned expenses aren't included.
4. Largest expense is the biggest actual expense. Tap it to edit.
5. Category bars: percentages roughly add to 100. Add an uncategorised expense: the total includes it and a note mentions it, with no "Uncategorised" row.
6. Turn income on and add income: an "Income and expenses" card appears with the difference note.
7. A month with no spending shows the empty message, and the trend still renders. A brand-new install shows "No spending recorded yet" in the trend.
8. Try a huge expense (e.g. 999999999999) and check the chart label and layout still fit. Check both themes and a small screen.

## Manual test checklist (Stage 6)
1. Home > tap the Charity card: the Charity screen opens on the current month with "Set amount".
2. Set amount 100000, percentage 5: target Rs. 5,000.00, progress bar empty.
3. Add donations (+): 3000 then 3000. The second pushes it past target: "given beyond your target"; the + button still works. Delete one: Undo restores it.
4. Edit a donation (tap it): change amount/description/date; the date picker only allows days in this month, not future days.
5. Change percentage to 6 after donating: target recalculates, donated stays.
6. Try percentage 101, 7.555, blank amount, 0 donation: each shows an error.
7. Home card now shows donated vs target; Home "Total expenses" does NOT change when you donate.
8. Go back a month: "No charity record" > Set up this month. Add some data to a past month, then return to the current month and note the Review banner appears for that past month; open it, add a note, complete. The banner disappears and a "Reviewed on..." card appears on that month.
9. Past-month settings edit shows the "Change a past month?" confirmation.
10. Dark and light themes.

## Manual test checklist (Stage 5)
1. Home shows the current month, "Total expenses" and the Rs. figure. Add an expense dated today: the figure rises by exactly that amount.
2. Add an expense dated later this month: figure does NOT change; a "Planned: ... (not counted yet)" line appears.
3. Use the month arrows: the figure changes; switch to Activity: it shows the same month; come back: still the same. Kill and reopen the app: current month.
4. Settings > Track income on: an Income card appears with Income, Expenses, Difference and the "not your bank balance" note. Turn off: card disappears.
5. Recent shows at most 5 items of the selected month; "View all" opens Activity. Tap one to edit. + opens the form.
6. Charity card says it isn't set up (expected until Stage 6).
7. A month with no data shows the empty message. Try a huge amount like 999999999999999 and confirm the figure still fits on one line.
8. Dark and light themes both look right.

## Manual test checklist (Stage 4)
1. Settings > Categories: list shows defaults. Add a custom category (pick an icon); try a blank name and a duplicate name (e.g. "food").
2. Edit your custom category (rename, change icon). Defaults show no edit button.
3. Delete a default category that has transactions: the dialog states how many; after deleting, those transactions show no category and amounts are unchanged.
4. With income on: make a category "Both", use it for an income, then try to set it to Expense only: it should be refused with a message.
5. Activity: month arrows (next disabled on current month; previous stops at the oldest month with data). Headers show Today / Yesterday / weekday.
6. Search "lunch" (case-insensitive). Use the type chips and the Category dropdown. Combine them; nothing matching shows "No matching transactions" with Clear filters.
7. Switch to a month with no data: "No transactions in <month>".
8. Add a transaction dated next month: it is saved but not visible until that month is reachable; one dated later this month shows Planned in the current month.
9. Switch to another tab and back: the selected month is kept. Kill and reopen the app: it starts on the current month.

## Manual test checklist (Stage 3)
1. Activity tab > + : form opens full screen, bottom bar hidden, keyboard opens on Amount.
2. Save with empty amount, "0", "12.345" (PKR): each shows the right error. "12.5" saves.
3. Blank description shows "Unnamed expense". Category chip optional; tap again to clear.
4. Pick a future date: Planned badge appears in the form and in the list.
5. Settings > Track income on: form shows Expense/Income selector; add income; list shows green +. Turn it off: income disappears from the list; turn on: it returns.
6. Tap a row to edit; change amount/date/category; save. Change date to previous month and confirm values saved.
7. Swipe a row left: deleted with Undo snackbar; Undo restores it.
8. Edit screen > Delete shows confirmation.
9. Rotate the device mid-form: typed text is kept. Switch theme: chips, date picker, snackbar look right in both themes.
10. Run TransactionMathTest (unit) and TransactionRepositoryTest (instrumented) and report.

## Manual test checklist (Stages 1 and 2, done)
1. App builds and launches; splash then Home.
2. Four tabs switch and keep state.
3. Settings > Appearance: Dark / Light / System update immediately, and persist after force-stop and relaunch.
4. Status/navigation bar icons stay readable in both themes.
5. Run `MoneyTest` (unit) and `MoneyPitDatabaseTest` (instrumented) and report results.
