# TLDC Android owner app — handover

> Historical implementation notes from the first Android build. The mobile API has since been integrated with the current storefront, and the signed APK is built as version 1.0.1. The older rollout status and commands below are retained for reference and should not be treated as current deployment status.

**Status: IN PROGRESS. No APK has been produced yet.**
The server-side mobile API and the full Compose app source exist. The first Android
compile failed in **Room/KSP**, not in the Compose UI; the cause is fully identified and
fixable in a few minutes (see 3.1). The error log is at:

- `C:\Users\Pc\AppData\Local\Temp\opencode\tldc-kotlin-build.log`
- `C:\Users\Pc\.local\share\opencode\shell\8e0e329415e9c98bb5a67efa9b511ef95b972efe\sh_23e7b0f470016EDBpjm2LytdJS.out`

The isolated local D1 database has been created successfully at
`C:\Users\Pc\AppData\Local\Temp\opencode\tldc-local-state` with all five migrations,
including `0005_mobile_sync.sql`.

---

## 1. Where the work lives

| Item | Value |
| --- | --- |
| Worktree | `C:\Users\Pc\TLDC-android` |
| Branch | `android-owner-app` |
| Base commit | `0c53c0b` (main) |
| Production site | `https://tldc.pages.dev/` |
| Owner register | `https://tldc.pages.dev/admin/` |
| D1 binding / DB | `tldc-db` / `5c16957b-ea0e-401c-9a85-f0aff653bd6c` |

The worktree is a linked worktree of `C:\Users\Pc\Downloads\tldc-owner-setup`.
Nothing has been committed. Server changes were staged with `git add`; the Android
project is untracked. Do not deploy from this worktree until the Cloudflare account /
project binding has been confirmed by the user (the user warned the linked account is
different from the expected one).

`git status --short` at handover:

```
 M .gitignore
A  migrations/0005_mobile_sync.sql
M  scripts/build-pages.js
M  src/account.js
AM src/mobile.js
M  src/pages-entry.js
M  src/worker.js
AM tests/mobile.test.js
M  tests/sqlite-adapter.js
?? android/
?? docs/ANDROID-HANDOVER.md
?? package-lock.json
```

**Never deploy to production or apply D1 migrations remotely without explicit approval.**

---

## 2. What is complete

### 2.1 Server mobile API (`src/mobile.js`, wired into the existing worker)

Additive endpoints under `/api/mobile/*`, authenticated by the existing owner session:

- `POST /api/mobile/login` — JSON username/password, no browser Origin required, returns
  `{token, expires_at, username, revision, authenticated}`. The token is the existing
  opaque 64-hex session token; only its SHA-256 hash is stored, exactly like the cookie
  session. Bearer parsing was added to `src/account.js` (`Authorization: Bearer <64 hex>`).
- `GET /api/mobile/session` — cheap change check returning `revision`, `change_seq`,
  `business_date`, `today_start`, `today_end`, `server_time`, and the three confirmed
  aggregates:
  - `today_booked_paise` — non-cancelled orders created today (IST)
  - `today_received_paise` — net payments received today, including payments on older orders
  - `outstanding_paise` — unpaid balance across open orders
- `GET /api/mobile/bootstrap` — bounded cache seed:
  - all services and shop settings
  - 200 most recent customers
  - 120 most recent orders + 500 open orders + up to 1,000 outstanding orders
  - all orders booked today
  - today's payments (up to 1,000) and their orders/customers
  - related items, payments and status history
  - `revision`, `change_seq`, IST context and the same aggregates
- `GET /api/mobile/changes?since=<revision>&after=<seq>&limit=300` — revision-based
  change feed from a new `change_log` table. Returns `reset_required` if the client's
  revision is ahead of the server.
- `GET /api/mobile/page?table=<allowlisted>&after=<id>&limit=500` — ID-cursor
  pagination, no 50,000-row cutoff.
- `GET /api/mobile/customer?id=` — customer + up to 200 orders + related rows.
- `GET /api/mobile/customers?q=&limit=` — escaped name/address/phone search.
- `GET /api/mobile/order?id=` — order + customer + related rows.

Writes still go through the existing `POST /api/mutations` path. This preserves the
existing idempotency (`mutation_log`), stale-revision conflict checks, row versions and
money/quantity validation. `src/worker.js` now writes one `change_log` row per changed
record inside the same D1 batch as the mutation, before `meta.revision` is updated.

Files changed on the server:

- `src/mobile.js` (new)
- `src/worker.js` — import/routing/change-log writer
- `src/account.js` — bearer auth and `/api/mobile/login`
- `src/pages-entry.js` — allowlist `/api/mobile/login`
- `scripts/build-pages.js` — include `src/mobile.js` in the Pages bundle
- `migrations/0005_mobile_sync.sql` (new) — `change_log` + seed for existing rows
- `tests/sqlite-adapter.js` — apply 0003, 0004, 0005 locally
- `tests/mobile.test.js` (new)

### 2.2 Server test status

`npm test` passes **20/20**, including:

- mobile login success/failure and bearer authorization
- bounded bootstrap, change replay and idempotent payment retry
- customer search/history scoping
- **50,010 synthetic customers paged in 500-row pages without a cutoff**
- all pre-existing domain/auth/mutation/backup tests

### 2.3 Android app source (Kotlin + Compose + Room)

All source is under `C:\Users\Pc\TLDC-android\android`.

Versions and configuration:

- applicationId `com.tldc.owner`, minSdk 26, target/compile 35
- versionName `1.0.0`, versionCode `1`
- AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01, Room 2.6.1,
  KSP 2.0.21-1.0.28, OkHttp 4.12, kotlinx.serialization 1.7.3
- default base URL `https://tldc.pages.dev`
- debug-only cleartext traffic and a debug-only server override (for `http://10.0.2.2:8788`)

Implemented:

- Login/logout. Token is AES-GCM encrypted with a key in Android Keystore.
- Room cache wiped on logout and when a different username signs in.
- Bounded bootstrap; cheap `session` revision + `change_seq` check; incremental change
  application; full bootstrap on business-date rollover or journal reset.
- Pending write persisted **before** the network call and retried with the same
  operation ID. A write is only reported as saved after the server confirms it.
- Dashboard shows **Booked today** and **Received today** separately, plus outstanding.
  It shows `—` instead of a cached total when the cached business date is not today.
  Server-confirmed aggregates are stored in `sync_meta`; they are never silently
  recomputed from an incomplete cache.
- Offline banner / read-only wording, last-confirmed time and pending-write retry/discard.
- Orders list with search and filters (all/open/due today/unpaid/booked today).
- Order detail: status tracker, stage advance, cancellation (only when fully reversed),
  payments, reversals with required reason, balance, notes, history.
- New order: existing/new customer, service lines, quantities, rates, per-line totals,
  discounts, delivery fee, advance + method, priority, source, due date, garment count.
- Customers list/search (local + full-register search), customer detail with lifetime
  totals, call/WhatsApp, order history and "new order for this customer".
- Receipt and garment-tag sharing via Android share sheet.
- JSON cache export via FileProvider (also copied to the clipboard).
- Branded warm-paper theme, TLDC mark, splash screen.

Key Android files:

- `android/app/src/main/java/com/tldc/owner/data/` — `Models.kt`, `OwnerDatabase.kt`,
  `OwnerRepository.kt`, `ApiClient.kt`, `Money.kt`, `SessionStore.kt`, `ServerConfig.kt`
- `android/app/src/main/java/com/tldc/owner/ui/` — `App.kt`, `OwnerViewModel.kt`,
  `LoginScreen.kt`, `DashboardScreen.kt`, `OrdersScreen.kt`, `OrderDetailScreen.kt`,
  `NewOrderScreen.kt`, `CustomersScreen.kt`, `CustomerDetailScreen.kt`, `MoreScreen.kt`,
  `Components.kt`, `Theme.kt`
- `MainActivity.kt`, `TldcApp.kt`, manifest, resources, ProGuard rules

### 2.4 Toolchain installed

- JDK 17: `C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot`
- Android SDK: `C:\Android\Sdk` (platform 35, build-tools 35.0.0, platform-tools,
  emulator, `system-images;android-35;google_apis;x86_64`)
- Gradle 8.9: `C:\Users\Pc\gradle-8.9\bin\gradle.bat`
- AVD creation command was run for `tldc_api35` (Pixel 6, API 35 x86_64); verify with
  `avdmanager list avd` because the output was truncated.
- WHPX acceleration is installed and usable.
- `npm install` completed; `npx wrangler --version` reports 4.171.0.
  npm skipped `esbuild`/`workerd` postinstall scripts (new allowScripts behaviour).
  If `wrangler dev` fails to start, run `npm install-scripts approve workerd esbuild`
  (or reinstall with scripts enabled), then retry.

---

## 3. Immediate next steps (in order)

### 3.1 Fix the Room/KSP compile (exact diagnosis — one root cause)

The compile did **not** fail on Compose. Every error is the same mistake: `@SerialName`
is a **kotlinx.serialization** annotation and does **not** rename Room columns. Room
derives columns from the Kotlin property names, so the real columns are `createdAt`,
`customerId`, `orderId`, `serviceId`, `paidAt`, `sortOrder`, etc. The `@Entity`
`indices = [Index("created_at") …]` and every snake_case column in the `@Query` SQL
therefore reference columns that do not exist.

Reported errors (from `tldc-kotlin-build.log`):

- `Models.kt:45` index `created_at` / `customer_id` does not exist on `orders`
- `Models.kt:69` index `order_id` / `service_id` does not exist on `order_items`
- `Models.kt:84` index `order_id` / `paid_at` does not exist on `payments`
- `Models.kt:96` index `order_id` does not exist on `status_history`
- `OwnerDatabase.kt:15` no such column `sort_order`
- `OwnerDatabase.kt:17` no such column `created_at`
- `OwnerDatabase.kt:21` no such column `paid_at`
- `OwnerDatabase.kt:31/33` no such column `created_at` (pending_operations)

**Fix (choose one, then rebuild):**

- **Preferred — make the Room schema snake_case explicitly.** Add
  `import androidx.room.ColumnInfo` and annotate every multi-word property in
  `Models.kt` with `@ColumnInfo(name = "…")` using the same snake_case names already
  used by the server payload, e.g.
  `@SerialName("created_at") @ColumnInfo(name = "created_at") val createdAt: String`.
  This keeps the DAO SQL and indices unchanged and keeps local columns aligned with
  the mobile API. Apply to `CustomerEntity`, `ServiceEntity`, `OrderEntity`,
  `OrderItemEntity`, `PaymentEntity`, `StatusHistoryEntity`.
- **Faster — switch Room to camelCase.** Change the `Index(...)` values in `Models.kt`
  and all snake_case identifiers in `OwnerDatabase.kt` queries to the property names
  (`createdAt`, `customerId`, `orderId`, `serviceId`, `paidAt`, `sortOrder`). Do not
  change the kotlinx `@SerialName` values — those are for the JSON wire format only.

Either fix touches only `android/.../data/Models.kt` and `android/.../data/OwnerDatabase.kt`
plus, for the preferred option, the same two files. Nothing else references those column
names: `OwnerRepository.kt` only puts `"order_id"` into outbound JSON payloads.

Then re-run only the Kotlin/KSP compile:

```powershell
$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot'
$env:ANDROID_HOME='C:\Android\Sdk'
$env:ANDROID_SDK_ROOT='C:\Android\Sdk'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
& 'C:\Users\Pc\gradle-8.9\bin\gradle.bat' -p 'C:\Users\Pc\TLDC-android\android' :app:compileDebugKotlin --console=plain
```

If new `e:` lines appear, they will now be ordinary Kotlin errors in the UI layer.
Watch for:

- Material3 clickable `Card(onClick = ...)` may need `@OptIn(ExperimentalMaterial3Api::class)`.
- `LifecycleEventEffect` requires lifecycle-runtime-compose 2.8.x (the dependency is present).
- Room 2.6.1 + Kotlin 2.0.21 + KSP 2.0.21-1.0.28 is a working combination; do not upgrade
  unless KSP itself fails.

### 3.2 Build the debug APK

```powershell
& 'C:\Users\Pc\gradle-8.9\bin\gradle.bat' -p 'C:\Users\Pc\TLDC-android\android' :app:assembleDebug --console=plain
```

Expected output:
`C:\Users\Pc\TLDC-android\android\app\build\outputs\apk\debug\app-debug.apk`

Then record:

```powershell
Get-FileHash '...\app-debug.apk' -Algorithm SHA256
```

Add a Gradle wrapper before handoff (`gradle wrapper --gradle-version 8.9`) so the
project does not depend on the machine-wide Gradle install.

### 3.3 Isolated local backend (do not touch production)

**Done:** all five migrations, including `0005_mobile_sync.sql`, were applied
successfully to a local-only D1 at:

```
C:\Users\Pc\AppData\Local\Temp\opencode\tldc-local-state
```

**Not done yet:** the local test owner row, starting `wrangler dev`, and the login check.

Create a **local test owner** (never commit the password or SQL file):

```powershell
$state='C:\Users\Pc\AppData\Local\Temp\opencode\tldc-local-state'
$env:TLDC_TEST_PASSWORD='choose-a-local-only-password'
node --input-type=module -e "
import {randomBytes,pbkdf2Sync} from 'node:crypto';
const salt=randomBytes(24),pass=process.env.TLDC_TEST_PASSWORD;
const hash=pbkdf2Sync(pass,salt,100000,32,'sha256').toString('hex');
console.log(\"INSERT INTO owner_accounts(username,salt,password_hash,updated_at) VALUES('owner','\"+salt.toString('hex')+\"','\"+hash+\"',\"+Math.floor(Date.now()/1000)+\");\");
" > "$env:TEMP\tldc-local-owner.sql"
npx wrangler d1 execute tldc-db --local --persist-to $state --file "$env:TEMP\tldc-local-owner.sql"
Remove-Item "$env:TEMP\tldc-local-owner.sql"
```

If `wrangler dev` fails with a `workerd`/`esbuild` binary error, the npm postinstall
scripts were skipped. Approve them and retry:

```powershell
npm install-scripts approve workerd esbuild
```

Then start the isolated server:

```powershell
npx wrangler dev --port 8788 --local --persist-to $state
```

Verify before touching the emulator:

```powershell
curl.exe -s -X POST http://127.0.0.1:8788/api/mobile/login `
  -H "Content-Type: application/json" `
  -d '{"username":"owner","password":"<local test password>"}'
```

Expected: a JSON token, revision, and `authenticated: true`. Then use the token against
`/api/mobile/bootstrap` and `/api/mobile/session`.

### 3.4 Emulator smoke test

1. Start the AVD (WHPX is available):

```powershell
& 'C:\Android\Sdk\emulator\emulator.exe' -avd tldc_api35 -no-snapshot -gpu swiftshader_indirect
```

2. Install:

```powershell
adb install -r 'C:\Users\Pc\TLDC-android\android\app\build\outputs\apk\debug\app-debug.apk'
```

3. In the debug app's login screen, open **Test server** and set
   `http://10.0.2.2:8788`. Sign in with the local test owner.
4. Run the required checks:
   - bad password rejected, good password accepted, logout wipes local data
   - create an order and a payment; confirm they appear through the web/API against the
     same local D1 database
   - update a record through the web register, then refresh the APK and confirm it appears
   - stop the server or enable airplane mode, restart the app: cached orders readable,
     clearly read-only, and today's KPI shows `—` rather than yesterday's number
   - interrupt a payment (kill server/network during submit), restore it, retry, and
     confirm exactly one payment exists (same operation ID)
   - change the business date / device date and confirm the dashboard bootstraps instead
     of showing stale today totals
   - page beyond 50,000 rows: this is already covered by the server test; do not raise
     the cutoff

### 3.5 Before any production rollout

The APK cannot work against production until the server-side changes are deployed:

1. `migrations/0005_mobile_sync.sql` must be applied to the production D1 database.
2. The updated worker/Pages bundle (including `src/mobile.js`) must be deployed.
3. The Cloudflare account/project must be confirmed with the user first. Do not apply
   remote migrations or deploy on the assumption that the linked account is correct.

Only then will the default `https://tldc.pages.dev` endpoint serve `/api/mobile/login`
and the other mobile endpoints. Until that rollout, test only with the debug override.

---

## 4. Sync design reference (for the next agent)

- **Read path:** Room first. On refresh, call `GET /api/mobile/session`. If
  `revision` and `change_seq` both match the local values, there is nothing to download.
  If they differ, call `/api/mobile/changes` from `(revision, change_seq)`, upsert the
  returned rows, and advance both cursors. `has_more` loops until the cursors match.
- **Reset/repair:** `reset_required`, a revision going backwards, or a revision that moved
  with no journal rows triggers a bounded `/api/mobile/bootstrap`.
- **Date rollover:** if the server `business_date` differs from the cached one, the client
  bootstraps before showing any totals. This prevents yesterday's cached total being shown
  as today's.
- **Aggregates:** dashboard KPIs use server-confirmed values from `session`/`bootstrap`,
  stored in `sync_meta`. They are only displayed when the stored business date is today.
- **Writes:** all writes use the existing operation envelope and `/api/mutations`. The
  operation is stored in `pending_operations` before sending. An uncertain send is retried
  with the same operation ID; the server's `mutation_log` makes it idempotent. A confirmed
  write is not converted into an error if the follow-up refresh fails.
- **Money:** integer paise; quantities integer milli-units;
  `line_total = floor((qty * rate + 500) / 1000)`; balance is zero for cancelled orders.
  These are reused on the client for display only — the server remains authoritative.

---

## 5. Known limitations / risks

- **No APK yet.** Kotlin compilation must be fixed first; the first full build also
  downloads/uses Compose, Room and KSP artifacts.
- **Debug signing only.** The trial APK is debug-signed. A release signing key must be
  created and stored outside Git before daily use; never ask the user to paste secrets
  into chat.
- **No emulator or physical-device run yet.** All UI behavior is unverified at runtime.
- **Server changes are not deployed.** Production still lacks `/api/mobile/*` and
  `change_log` until an approved rollout.
- **Room is not SQLCipher-encrypted.** The app relies on Android app-private storage and
  file-based encryption. The Keystore-encrypted item is the bearer token. If the owner
  wants database-at-rest encryption as well, add SQLCipher and a key alias in the
  Keystore, then update the More-screen wording.
- **`push`/`pull`-to-refresh is not implemented.** Refresh is explicit and on app resume.
- **Web register parity:** the APK intentionally uses the mobile API; the existing web
  register endpoints and `LIMIT 50001` snapshot path were left unchanged. Do not point
  the APK at `/api/snapshot`.
- **Line endings:** the worktree's tracked files were normalized to LF after Git had
  checked them out as CRLF; `git diff` is clean for them. Avoid reintroducing unrelated
  churn.
- **Cloudflare account mismatch:** the user explicitly warned that the account linked to
  the project is different from what might be assumed. Confirm before deploying.

---

## 6. Security / constraints

- Preserve the ₹0/month constraint; do not enable paid plans or metered services.
- Do not put customer records, exports, backups, passwords, tokens or signing keys in Git.
- Keep D1 as production storage; the APK contains no D1 SQL or credentials.
- Authenticate every mobile endpoint; fail closed on missing/invalid sessions.
- Use only isolated/local D1 for write tests; production records must not be mutated during
  development.
- Ask before any production deploy or migration, and state clearly that the delivered APK
  needs the matching server rollout.

---

## 7. Quick command reference

```powershell
# Server tests
cd C:\Users\Pc\TLDC-android
npm test

# Build debug APK
$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot'
$env:ANDROID_HOME='C:\Android\Sdk'
$env:ANDROID_SDK_ROOT='C:\Android\Sdk'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
& 'C:\Users\Pc\gradle-8.9\bin\gradle.bat' -p 'C:\Users\Pc\TLDC-android\android' :app:assembleDebug --console=plain

# APK + hash
Get-ChildItem 'C:\Users\Pc\TLDC-android\android\app\build\outputs\apk\debug'
Get-FileHash 'C:\Users\Pc\TLDC-android\android\app\build\outputs\apk\debug\app-debug.apk' -Algorithm SHA256

# Local isolated backend
$state='C:\Users\Pc\AppData\Local\Temp\opencode\tldc-local-state'
npx wrangler d1 migrations apply tldc-db --local --persist-to $state
npx wrangler dev --port 8788 --local --persist-to $state

# Emulator
& 'C:\Android\Sdk\emulator\emulator.exe' -avd tldc_api35 -no-snapshot -gpu swiftshader_indirect
adb install -r 'C:\Users\Pc\TLDC-android\android\app\build\outputs\apk\debug\app-debug.apk'
```
