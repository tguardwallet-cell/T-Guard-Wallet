# T-Guard Wallet (USDT / TRX on TRON)

Non-custodial wallet — native **Kotlin** Android app (Jetpack Compose + Trust Wallet Core) and a Cloudflare Worker proxy.
Keys are created, encrypted and used only on the phone.

## Layout
- `native/` → the Android app (`com.tguard.wallet`)
- `worker/` + `wrangler.toml` → Cloudflare Worker (allow-listed TronGrid proxy, prices, token lists, signed FCM registration, cron push)
- `privacy.html` → privacy policy (bundled into the app by CI; also host it for the Play listing)
- `store/` → Play Store assets
- `tests/` → Worker tests (`npm test`)
- `legacy-capacitor/` → archived first version (Capacitor 1.x), not built

## Builds (GitHub Actions)
| Workflow | Output | Use |
|---|---|---|
| **Build T-Guard Wallet (official, Google Play)** | `GooglePlay-Release-AAB`, `TGuard-Wallet-APK` | the real app: `com.tguard.wallet`, screenshots blocked |
| **Build Kotlin app (T-Guard Next)** | `TGuard-Next-APK` | test app: `com.tguard.wallet.next`, installs beside the real one, screenshots allowed — never upload to Play |
| Deploy Cloudflare Worker | — | on every change in `worker/` |

`versionCode` = 2000 + run number (always above the 1.x Capacitor builds). Target API 36.

## Secrets (never commit)
- GitHub: `KEYSTORE_BASE64`, `KEYSTORE_PASS`, `KEY_ALIAS`, `KEY_PASS`, `GOOGLE_SERVICES_JSON`, `CLOUDFLARE_API_TOKEN`, `CLOUDFLARE_ACCOUNT_ID` (optional `GPR_TOKEN`).
- Cloudflare Worker: `TRONGRID_API_KEY`, `FIREBASE_SERVICE_ACCOUNT`.
- Keep a private backup of the upload keystore; losing it blocks future updates (Play App Signing recommended).

## Before publishing
- Support e-mail: `SUPPORT_EMAIL` in `native/.../ui/Phase5.kt` and `CONTACT_EMAIL` in `privacy.html`.
- Host `privacy.html` and put its URL in the Play Console; Data Safety: FCM token + wallet address (optional, deletable in-app), nothing sold, encrypted in transit.
- Declare the app as a non-custodial wallet. Test with tiny real amounts first.

## Upgrading from 1.x
Wallets saved in the 1.x app are not carried over (they were encrypted inside its WebView). Import them again with the recovery phrase or private key.
