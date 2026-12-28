# MillX System Architecture & Security/QA Audit

## 1. Detected Project Architecture
- **Android Mobile Application (`D:\MillX\froentend` / `froentend/`):**
  - Package: `com.example.millx` (`compileSdk` / `minSdk` via `build.gradle.kts`, `AndroidManifest.xml`).
  - Launcher Activity: `SplashActivity` -> `RoleSelectionActivity` -> `UserLoginActivity` / `AdminLoginActivity`.
  - Networking: Retrofit 2 + OkHttp (`ApiClient.java`) pointing to `http://10.206.60.80/millx_api/`.
  - Authentication: `SessionManager` stores `auth_token` in `SharedPreferences` (`MillXPrefs`). `ApiClient.java` attaches `Authorization: Bearer <token>` via an OkHttp interceptor on every request.
- **React Website (`D:\MillX-Web` / `web/`):**
  - Stack: React 18, Vite 6, React Router 6, Axios, Lucide icons.
  - Networking: `src/api/client.js` sends requests to `/millx_api/` (proxied by `vite.config.js` to `http://127.0.0.1/millx_api/`).
  - Authentication: `localStorage` (`millx_auth_token`, `millx_auth_user`) with an Axios request interceptor attaching `Authorization: Bearer <token>`.
  - Two-way sync: `SyncContext.jsx` polls every 5 seconds and on window focus/online events.
- **PHP Backend (`D:\MillX\backend\millx_api` / `backend/millx_api/`):**
  - Endpoints grouped into `auth/`, `user/`, `admin/`, `notifications/`, `config/`, and `uploads/`.
  - Token validation queries `user_tokens` joined with `users` (`role IN ('user', 'admin')`).
- **MySQL Database (`millx_db`):**
  - Configured in `backend/millx_api/config/db.php` (`host=localhost`, `user=root`, `db=millx_db`).
  - Core tables: `users`, `user_tokens`, `machines`, `products`, `prices`, `stock`, `orders`, `feedback`, `notifications`, `activity_logs`, `payment_settings`.
- **GitHub Repository:**
  - Remote `origin`: `https://github.com/sukuna-vijay/MillX1.git` (`main` branch).

## 2. Identified Defects & Safe Hardening Applied
1. **Unprotected Admin Write & Setup Endpoints (HIGH):**
   - `admin/machine_add.php`, `admin/machine_update.php`, `admin/machine_delete.php`, `admin/price_add.php`, `admin/price_update.php`, `admin/price_delete.php`, `admin/stock_add.php`, `admin/stock_update.php`, `admin/stock_delete.php`, and setup/migration scripts lacked token/admin enforcement.
   - **Safe Fix:** Both Android (`ApiClient.java`) and Web (`client.js`) already send `Authorization: Bearer <token>`. Enforcing `auth/check_admin.php` (with `role === 'admin'` check) blocks unauthorized callers without affecting Android or Web.
2. **Verbose PHP Error Display (MEDIUM):**
   - `ini_set('display_errors', 1)` was enabled in `auth/login.php`, `auth/check_admin.php`, `admin/machine_delete.php`, `admin/machine_status_update.php`, `admin/machine_update.php`, and `admin/force_reset.php`.
   - **Safe Fix:** Set `display_errors = 0` so stack traces/paths are never leaked in HTTP responses.
3. **Global Cleartext Traffic in AndroidManifest (MEDIUM):**
   - `android:usesCleartextTraffic="true"` was set globally.
   - **Safe Fix:** Added `res/xml/network_security_config.xml` permitting HTTP only for local development hosts (`10.206.60.80`, `10.0.2.2`, `localhost`, `127.0.0.1`) while defaulting `cleartextTrafficPermitted="false"` for all other domains.
4. **Play Store Pre-Submission Findings (Advisory):**
   - `SharedPreferences` (`MillXPrefs`) stores `auth_token` unencrypted; migrating to `EncryptedSharedPreferences` is recommended before Play Store release (no functional change needed for local testing).
   - No `MANAGE_EXTERNAL_STORAGE` permission is declared (compliant with scoped storage).
