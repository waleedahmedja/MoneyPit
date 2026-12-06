# Money Pit: release QA checklist

Work through this on a real phone (and ideally on an emulator at a small size) before every release.
Tick each line, and note the device and Android version at the top. Anything that fails goes in `PROJECT_STATUS.md` under Known bugs.

**Device / Android version:** ______________   **Build:** ______________   **Date:** ______________

## 1. Automated checks
- [ ] `./gradlew testDebugUnitTest` passes (all unit tests)
- [ ] `./gradlew connectedDebugAndroidTest` passes on an emulator/device (database, backup and user-journey UI tests)
- [ ] Android Studio: Analyze > Inspect Code shows no errors; warnings reviewed
- [ ] `./gradlew assembleRelease` succeeds (shrinking on) and the release APK launches and works
- [ ] On the RELEASE APK (not the debug build): Export a backup and Restore it. Code shrinking can break this even when debug works

## 2. First run and data safety
- [ ] Fresh install shows onboarding once; every step works; Back goes to the previous step
- [ ] Updating over an older build that has data does NOT show onboarding
- [ ] Kill the app (swipe away) and reopen: data and settings are still there
- [ ] Rotate on every screen (Home, Activity, Insights, Settings, form, Charity, Categories): nothing is lost, including text typed in a form
- [ ] Turn on "Don't keep activities" (Developer options), then navigate around: no crashes, forms keep their text
- [ ] Airplane mode on: everything works, including all three legal pages

## 3. Money correctness (use a calculator)
- [ ] Add expenses 0.10 + 0.20: total shows exactly 0.30
- [ ] A very large amount (999999999999999) fits on Home without wrapping
- [ ] Future-dated expense: shows "Planned", is NOT in Total expenses, Insights or daily average; it appears in its own month
- [ ] A transaction entered today but dated next month appears in next month, and is not lost
- [ ] Donating does not change Total expenses; deleting a category keeps its transactions
- [ ] Charity: 100,000 at 5% = 5,000; raise to 6% after donating 3,000: target 6,000, donated stays 3,000, remaining 3,000
- [ ] Daily average equals total / days elapsed (current month) or / days in month (past month)
- [ ] Switching currency changes only how amounts look; switching back restores them exactly

## 4. Backup and restore
- [ ] Export, open the file in a text editor: readable JSON with your records
- [ ] Restore it after making changes: data returns exactly; "Undo last restore" brings the changes back
- [ ] Restore on a fresh install (clear app data first): everything returns, including custom categories and charity data
- [ ] Restore a photo, an empty file, and a backup with one amount edited by hand: each is refused clearly and nothing changes
- [ ] Interrupt a restore (switch apps / lock the screen during it): data is never half-restored

## 5. Look and feel
- [ ] Dark, Light and System themes all look right on every screen; switching is immediate and persists
- [ ] Status bar and navigation bar icons stay readable in both themes
- [ ] Text buttons (Save, Cancel, Next, Edit) are clearly readable in the light theme
- [ ] Empty states: new install, empty month, no search matches, no donations, no categories
- [ ] Long descriptions and long category names are cut off neatly, not overlapping
- [ ] No screen scrolls sideways; nothing is hidden behind the keyboard or the navigation bar

## 6. Accessibility
- [ ] Settings > Display > Font size and Display size at the largest: nothing is cut off or unusable
- [ ] TalkBack: every button announces a meaningful name (icon buttons, the add button, month arrows, chart bars)
- [ ] TalkBack: the trend chart bars read their month and amount; progress bars read their value
- [ ] All tap targets are comfortable to hit (minimum 48 dp)
- [ ] Switch Access / keyboard navigation can reach every control (try a Bluetooth keyboard if available)

## 7. Devices and versions
- [ ] Android 8.0 (API 26) emulator: installs, launches, adaptive icon displays, no crashes
- [ ] A recent Android version: edge-to-edge looks right with gesture and 3-button navigation
- [ ] Small phone (about 360 x 640 dp) and a large phone / tablet: layouts stay usable

## 8. Privacy and release hygiene
- [ ] The manifest has no INTERNET permission (a unit test also enforces this)
- [ ] No analytics, advertising or tracking libraries (a unit test also enforces this)
- [ ] About > Privacy Policy, Terms of Use and Open-source licences open offline and read correctly
- [ ] No signing keys, passwords or `local.properties` in the repository
