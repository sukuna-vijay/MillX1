# Google Play Store Pre-Submission Compliance Audit — MillX

| Check | Status | Details |
| :--- | :--- | :--- |
| Scoped Storage (`MANAGE_EXTERNAL_STORAGE`) | **PASS (0 Critical)** | Not declared; uses `READ_MEDIA_IMAGES` and `maxSdkVersion="32"` legacy storage flags. |
| Network Security (`usesCleartextTraffic`) | **PASS (0 High)** | `usesCleartextTraffic="false"` globally with `network_security_config.xml` scoped only to local dev hosts (`10.206.60.80`, `10.0.2.2`, `localhost`, `127.0.0.1`). Before production Play Store upload, remove `10.206.60.80` / `10.0.2.2` and point `ApiClient.BASE_URL` to HTTPS. |
| Exported Components | **PASS** | Only `SplashActivity` has `android:exported="true"`; all other activities have `android:exported="false"`. |
| Runtime Permissions | **PASS** | `CAMERA` and `POST_NOTIFICATIONS` requested at runtime via `ActivityCompat.requestPermissions`. |
| Token Storage (`SessionManager`) | **ADVISORY (Low)** | `MillXPrefs` uses standard `SharedPreferences`. Recommend migrating to `EncryptedSharedPreferences` for Play Store release. |
| Privacy Policy & Placeholder Cleanup | **ADVISORY (Low)** | Host a public Privacy Policy URL in Google Play Console before production release. |

**Result:** `0 Critical, 0 High, 0 Medium` blockers for QA/staging; 2 release-checklist advisories documented above.
