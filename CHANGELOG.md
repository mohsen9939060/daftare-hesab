# Changelog

Format: [SemVer](https://semver.org/). Newest first.

## 0.2.0 - 2026-12-13
### Added
- Room database (customers, transactions) with money as whole-Toman `Long`; balance computed in SQL.
- Persian (Jalali) calendar conversion (verified against the jdatetime library), weekday names, month names in three languages.
- Digit styles (Persian, Arabic-Indic for Kurdish, Latin), money formatter and tolerant money parser.
- Input validation rules and `LedgerRepository`.
- "Internal check" screen: today's Jalali date, live amount parsing, and a database self-test running in an in-memory database.
- Unit tests: Jalali dates (round trip of 25,000+ days), formats, parser, validation rules, translation arrays.

### Changed
- Home screen gets a button to the internal check; stage note updated.

## 0.1.0 - 2026-12-13
### Added
- Project foundation: Gradle (version catalog), Kotlin 2.0.21, Jetpack Compose, Material 3.
- GitHub Actions workflow: unit tests, release build, signing from Secrets, artifacts (universal APK, per-ABI APKs, R8 mapping, test report).
- Five themes (Paper, Turquoise, Saffron, Graphite dark, High contrast) driven by one HSL token file; theme saved on device.
- Three languages: Persian (default), English, Kurdish Sorani; automatic RTL/LTR; in-app language switch.
- Vazirmatn font bundled in the APK (SIL OFL).
- Home screen with live preview, theme picker and language picker.
- Automated tests: HSL conversion, contrast of every theme, translation key parity, no hard-coded UI strings.
- `docs/Manual.html`, `docs/PROJECT_STATE.md`.
