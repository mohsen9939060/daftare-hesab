# Changelog

Format: [SemVer](https://semver.org/). Newest first.

## 0.14.0 - 2026-12-26
### Fixed
- The 0.13.0 build failed: the customer list title got the `modifier` argument twice.
### Added
- Pro screen: "Get an activation key" opens the seller's Telegram chat (`SellerContact`) with the device code pre-filled and copied.

## 0.13.0 - 2026-12-26
### Improved (accessibility)
- Large system font (1.3x and up): amounts move under names in customer, invoice and top-debtor rows; transaction rows and the date picker are stacked.
- Screen readers: screen titles are headings; errors, activation results and date changes are announced; chart columns report their selected state; decorative letters and symbols are skipped.
- The chart's axis numbers no longer grow past their narrow columns.

## 0.12.0 - 2026-12-26
### Added
- Offline crash report: the last crash is stored in private app storage and can be shared or deleted in Settings > Support. Exception messages are left out so no customer data is included.
- Call button on the customer page (opens the dialer; no permission).
- Unit tests for the report builder and its storage.

## 0.11.1 - 2026-12-22
### Fixed
- Build failed with "Unresolved reference 'license'": the license code lived in source folders named `license`, which were missing from the repository after copying the ZIP (a copy rule that skips any folder called `license` is the likely cause). The code now lives in `core/pro` and `ui/pro` (package names changed; no behaviour change). The seller tool stays in the root `license/` folder, which the app build does not need.

## 0.11.0 - 2026-12-22
### Added
- Pro license, fully offline: a key is `PAYLOAD.SIGNATURE` (RSA-2048 / SHA-256) bound to a short device code shown in Settings > Pro version; optional end date for subscriptions. The app holds only the public key (CI variable `DAFTAR_LICENSE_PUBLIC_KEY`).
- License screen: status, device code with copy button, paste/activate box, remove license.
- Free-version limits (one place: `Entitlements`): 20 customers (existing ones stay usable), today's report only, small badge on invoices, no backup file and no Excel export. Restoring a backup is always free.
- Seller tool `license/tools/dh_license.py` (genkey / issue / pubkey) with a step-by-step guide in `license/README.md`.
- CI: warns when the public key variable is missing (fails if `DAFTAR_REQUIRE_LICENSE_KEY=true`).
- Unit tests: key verification (Python-made keys), device codes, free/pro limits.
### Notes
- Without the public key a build behaves as the free version. Store billing (Bazaar/Myket) is not connected.
- A rolled-back phone clock cannot revive an expired subscription.

## 0.10.0 - 2026-12-21
### Added
- Backup: Settings > Backup saves everything (customers, transactions, invoices, saved items, business name/phone/country code, reminder texts, logo) to one JSON file the person picks (Drive, memory card...). No storage permission is needed.
- Restore: the file is fully checked first (structure, value ranges, every link, unique invoice numbers and item names); a confirmation shows how many customers/transactions/invoices it holds and its date; then all data is replaced inside ONE database transaction, so a failure leaves the old data untouched. A newer-format or damaged file is refused with its own message.
- A backup is decoded again right after it is built and is never written if it could not be restored.
- Excel export: .xlsx with three sheets (customers with balance, transactions, invoices); right-to-left for Persian/Kurdish, frozen header, numbers as numbers, Jalali dates in Latin digits. Text is never treated as a formula.
- Internal check: new row for backup round trip and ZIP creation (16 rows).
- Unit tests: JSON, backup codec and validation, xlsx writer and totals.
### Notes
- The app lock (PIN) and the theme/language are not part of a backup.
- No new dependency (JSON and xlsx are written by the app itself). Database schema unchanged (still v3).

## 0.9.0 - 2026-12-21
### Added
- App lock: 4-digit PIN (Settings > App lock) with set, change and turn-off flows; a full-screen lock with a large number pad (digits in the app language, always 1-2-3 layout).
- Fingerprint shortcut (androidx.biometric, strong biometrics only); the PIN always works.
- Auto-lock after leaving the app: immediately / 1 minute (default) / 5 minutes. Rotation and language change never lock; a fresh process always starts locked.
- Wrong-PIN slowdown: 4 free tries, then waits of 30 s, 1, 5, 15 and 60 minutes (a restart does not shorten the wait).
- Recent-apps preview is blank while the lock is on (FLAG_SECURE only while the app is not in front).
- Internal check: new row for PIN hashing (15 rows).
- Unit tests: PIN hash, lockout table, attempt flow, auto-lock policy.
### Notes
- The PIN is stored as a salted PBKDF2 hash in its own preferences file; it cannot be recovered. The database is not encrypted.
- New dependency: androidx.biometric 1.1.0; new permission USE_BIOMETRIC.

## 0.8.0 - 2026-12-16
### Added
- Reports screen (button on the customers screen): total receivables with the number of debtors (and the credit customers hold), sales and receipts of a day / week (Saturday-Friday) / Persian month with previous/next navigation, receipts split by payment method, the change in total debts, a bar chart of the last 12 months of sales, and the 10 biggest debtors (tap to open the customer).
- All figures update live when transactions change. No database change.
- Internal check covers the report queries (14 rows).

## 0.7.1 - 2026-12-16
### Fixed
- Choosing a logo always failed with "Could not read the picture" (any JPEG/PNG). The size-reading step returns no bitmap by design and the code treated that as an error.
- Logos from camera photos are now turned upright using the EXIF orientation (they would have appeared sideways or upside down).

## 0.7.0 - 2026-12-16
### Added
- Invoice preview: the invoice page exactly as it will be sent (A5), with business name, phone, logo, items table, discount, total, note and the small "made with" badge.
- Export as PNG (image) and PDF (A5 pages, long invoices continue on the next page) and share through the system share sheet (WhatsApp, Telegram, messages, mail, "save to files").
- "Save and preview / send" button in the invoice form and a "Preview and send" button on every invoice in the customer page.
- Internal check now builds a sample invoice image and PDF on the phone (13 rows).

## 0.6.1 - 2026-12-16
### Fixed
- InvoiceTest `totalOverTheLimitIsRejectedWithoutOverflow` built an invoice line with a 15-digit unit price, which the app (correctly) rejects as an invalid price before checking the total. The test now uses a valid 12-digit price with quantity 600. No app behavior changed.

## 0.6.0 - 2026-12-13
### Added
- Invoices per customer: items (name, quantity, unit price), discount, date, note, live totals; create, edit and delete. Invoice numbers run 1, 2, 3 ...
- Optional "record the total as the customer's debt": a purchase with the invoice total is added to the statement and kept in step when the invoice is edited or deleted.
- Saved items list (name + usual price) with a picker inside the invoice form and a management screen in Settings.
- Business information in Settings: name, phone and logo (chosen with the system photo picker, shrunk and kept only inside the app).
- Reusable DateField component (also used by the transaction form).
- Internal check now covers invoices and saved items (12 rows).

### Changed
- Database version 3 with a real migration (invoices, invoice_items, saved_items); existing data is kept.

## 0.5.1 - 2026-12-13
### Fixed
- The reminder message template in Settings always showed English after switching language, and editing it changed every language. Each language now has its own template, and the text shown follows the current language (its default text until you edit it).

## 0.5.0 - 2026-12-13
### Added
- Debt reminder for debtors: message from an editable template ({name}, {amount}), sent by SMS, WhatsApp or any other app (the person taps "send"; no SMS permission).
- Settings: reminder template with live preview and reset, and the country code used for WhatsApp numbers.
- Payment promise date per customer with a morning notification on that day (WorkManager, once per promise, Android 13+ permission requested when needed). Tapping the notification opens the customer.
- Phone helpers: international number and wa.me link builder.

### Changed
- Database version 2 with a real migration (customers.promiseDateEpochDay); existing data is kept.
- Internal check now tests promises and editing keeps them (10 rows).

## 0.4.0 - 2026-12-13
### Added
- Customer page: current balance (red/green/neutral), two big buttons "Record purchase" and "Record payment", and the full statement (newest first) with the running balance after each transaction.
- Record, edit and delete transactions: amount (any digits, live formatted preview), Persian date (today / yesterday / custom picker), optional description, payment method (cash, card, cheque) for payments.
- Persian-calendar date picker dialog with large +/- buttons.
- After adding a customer the app opens their page.
- Internal check now tests editing/deleting a transaction (9 rows).

### Fixed
- Phone numbers picked from contacts are cleaned immediately ("+98 918 886 8486" -> "+989188868486").

## 0.3.0 - 2026-12-13
### Added
- Customer list as the main screen: balance in red (owes) / green (in credit) / neutral (settled), last transaction date.
- Search by name or phone (tolerant of ZWNJ, Arabic/Persian letters, Kurdish letters, any digit style) and three sort orders (highest debt, latest transaction, name).
- Add, edit and delete customers; delete asks for confirmation. Add from phone contacts without the READ_CONTACTS permission.
- Loading, error (with retry), empty and "nothing found" states.
- Settings screen (appearance, language, internal check) moved off the home screen.
- `LedgerRepository.getCustomer/updateCustomer`; the internal check now also tests editing.

### Changed
- Navigation: customers -> form / settings -> internal check, with Back handling.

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
