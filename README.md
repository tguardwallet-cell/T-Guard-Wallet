# T-Guard Wallet (USDT / TRX on TRON)

Non-custodial wallet — Capacitor 8 app + Cloudflare Worker proxy. Keys never leave the device.

## Layout
- `index.html`, `src/` (app.js, vault.js, extras.js, input.css), `privacy.html` → built into `www/` by `npm run build:web`
- `worker/` + `wrangler.toml` → Cloudflare Worker (allow-listed TronGrid proxy, signed FCM registration, cron push)
- `android-src/` + `scripts/android-configure.py` → patched into the generated Android project by CI
- `tests/` → `npm test`

## 1. Cloudflare
1. Create the KV namespace (or keep the id in `wrangler.toml`).
2. Secrets (never commit): `npx wrangler secret put TRONGRID_API_KEY` and `FIREBASE_SERVICE_ACCOUNT` (full JSON).
3. GitHub secrets `CLOUDFLARE_API_TOKEN`, `CLOUDFLARE_ACCOUNT_ID` → workflow *Deploy Cloudflare Worker* deploys on every change in `worker/`.
4. If your worker URL differs, change `WORKER_URL` in `src/app.js` **and** `connect-src` in `index.html`.

## 2. Android signing (once)
1. Run workflow **Create upload keystore (run ONCE)**; download the artifact, add its 4 values as GitHub secrets
   (`KEYSTORE_BASE64`, `KEYSTORE_PASS`, `KEY_ALIAS`, `KEY_PASS`), then **delete the artifact and the file**.
2. Keep a private backup of the keystore — losing it blocks future updates (Play App Signing is recommended).
3. Add `GOOGLE_SERVICES_JSON` secret (or commit `google-services.json`).
4. Push to `main` → *Build signed Play AAB* → download `GooglePlay-Release-AAB`. `versionCode` = run number.

## 3. Google Play
- Target API 36 is required (set by CI). Host `privacy.html` (e.g. GitHub Pages) and put its URL in the Play Console.
- Replace `CONTACT_EMAIL` in `privacy.html`.
- Data Safety form: collects *device or other IDs* (FCM token) and *wallet address* (user IDs/financial info → not shared, optional, deletable in-app); no data sold; encrypted in transit; deletion available in Settings.
- Finance/crypto policy: declare the wallet as non-custodial; no exchange/custody services.

## Important changes vs the old version
- PIN is 6 digits, mandatory, and encrypts the vault (PBKDF2 600k + AES-GCM); lockout after 5 failures.
- Recovery phrases now use the standard TRON path `m/44'/195'/0'/0/0`. Wallets created by the old app used the Ethereum path → **import them by private key**, not by phrase.
- No CDN scripts; strict CSP; fee address is fixed in the app.

## Not verified in the build environment
CI build, TronWeb/ethers flows against the network, the Android plugin on a device (it compiles against stubs only), Tailwind v3 output, font file names, Capacitor 8 plugin versions. Test a debug build on a real phone with tiny amounts before publishing.
