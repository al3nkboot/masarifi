# Google Play launch checklist — Masarifi 3.2.0 (`play` edition)

Prepared locally; nothing here is published. Signing, Play Console entry and submission stay with the owner.

## Build

- Edition: `play` flavor (`bundlePlayRelease` for the AAB). It has no `READ_SMS`/`RECEIVE_SMS`
  permission and no SMS receiver in its merged manifest, no external update check and no external
  payment link. The `full` edition (bank SMS) stays for direct download only.
- `targetSdk 36`, R8 minify + resource shrink on release builds.
- Sign with the existing release key (same certificate as the installed copies) and verify the
  final AAB/APK certificate and SHA-256 before upload.

## Permissions in the `play` merged manifest (audit)

- `INTERNET` — only so Google Play services can fetch the receipt-OCR model once on first use;
  the app itself sends no user data anywhere.
- `POST_NOTIFICATIONS` — budget/bill alerts and the optional pinned safe-to-spend line.
- `USE_BIOMETRIC` / `USE_FINGERPRINT` — the optional app lock (off unless the user enables it).
- WorkManager library permissions (`WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED`,
  `FOREGROUND_SERVICE`) — automatic backup, sync and the daily check.
- No SMS, contacts, location, camera or storage permission: photos and files come from the
  system picker the user drives.

## Console forms

- Privacy policy: `https://al3nkboot.github.io/masarifi/privacy-policy.html` (contact:
  `hazard7791@gmail.com`). Paste it in the Console and the store listing (the app already links to
  the same page from More → Privacy policy).
- Data safety: draft answers in `docs/data-safety.md`; re-check Google's current ML Kit
  data-disclosure guidance before submitting.
- Financial features declaration: the app is a personal expense tracker; it does not move money,
  lend, or connect to bank accounts. Declare accordingly in the Console.
- Ads: none. Target audience: adults. Content rating questionnaire: utility/finance, no user content.
- Store listing (Arabic first, English second): reuse the README description and screenshots;
  retake screenshots showing the floating nav before submitting.

## Before submitting

- Trial the signed build on a real device: floating nav hide/show, financial-month start day
  (25/28 and a short month), backup restore from a 3.1.0 file, receipt OCR first use.
- Closed testing track first if the developer account requires it, then production.
