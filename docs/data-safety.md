# Google Play — Data safety form (draft answers) · Masarifi 3.2.0 (play edition)

> Draft for the owner to review in Play Console → App content → Data safety. Based on the 3.2.0 `play`
> edition: no SMS permission, no external update check, no external payment link. `INTERNET` remains only
> so Google Play services can fetch the receipt-OCR model once on first use; the app itself sends no user
> data anywhere. No analytics/ads/crash SDKs of our own (Room, WorkManager, Compose, ML Kit on-device OCR).
> Before submitting, re-check Google's current ML Kit data-disclosure guidance for the Play-services
> text-recognition library and align the form with it.

## Data collection and security
| Question | Answer | Why |
|---|---|---|
| Does your app collect or share any of the required user data types? | **No** | The Play edition makes no network calls of its own. The developer has no server and receives nothing. Backup/sync files go only where the user picks via SAF. |
| Is all user data encrypted in transit? | *(not asked when "No" above)* | No user data is sent anywhere. |
| Do you provide a way for users to request that their data be deleted? | *(not asked when "No")* — if asked: data is on-device; users delete it in-app / clear app data / uninstall | |

## Per data type (all "Not collected, not shared" by the developer)
| Category | Collected | Shared | Notes |
|---|---|---|---|
| Messages → SMS | No | No | The Play edition has no SMS permission at all; entry is manual. |
| Financial info (transactions, budgets, bills, card last 4) | No | No | Stored on device only |
| Location, Personal info, Contacts, Photos/videos, Audio, Calendar, Health | No | No | |
| Files & docs | No | No | Backup/sync/CSV files are written only to a location the **user** picks via SAF (e.g. Google Drive); user-initiated, not collection. Receipt photos are picked by the user and read on the device; they are never uploaded. |
| Photos/videos (receipt OCR) | No | No | The recognition model (about 10 MB) is downloaded by **Google Play services** on first use; the photo itself never leaves the device. A device without Play services gets a clear message and the rest of the app keeps working. |
| App activity, Web browsing, App info & performance | No | No | No analytics or crash reporting |
| Device or other IDs | No | No | No AD_ID permission |

## Other declarations
- **Ads:** No ads.
- **Android system backup:** disabled (`allowBackup="false"`, `fullBackupContent="false"`, `dataExtractionRules` exclude everything for cloud backup and device transfer).
- **SMS permissions:** none in the `play` edition (READ_SMS / RECEIVE_SMS and the SMS receiver are stripped from its merged manifest), so no SMS *Permissions Declaration* is needed for Play. The `full` edition keeps them for direct download only.
- **Target audience:** 18+ / general adults (finance utility).
- **Privacy policy URL:** `https://al3nkboot.github.io/masarifi/privacy-policy.html` (contact: `hazard7791@gmail.com`).
- **Independent security review:** No.

## Consistency check
Matches `docs/privacy-policy.md` (on-device only, Play edition has no SMS permission and no external
update/payment links, backups/sync only where the user chooses and unencrypted, no ads/analytics/trackers).
