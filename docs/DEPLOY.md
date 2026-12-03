# Deployment guide — ₹0 target

## A. Recommended: Cloudflare Worker with static assets and D1

This is a same-origin static frontend plus a small Worker. It uses the free `workers.dev` hostname, so no domain purchase is needed. The Worker serves assets and performs signed JWT validation for `/api/*`; the Cloudflare Access edge login protects the URL as an additional boundary. The application fails closed when its Access variables are missing.

### 1. Prepare

- Create or use a Cloudflare Free account. Confirm the **Workers Free** plan and free Cloudflare Zero Trust/Access plan eligibility. Do not enable Workers Paid, paid SMS, paid databases or billable add-ons. Existing internet/printing supplies are outside the ₹0 software budget.
- Use Node.js 22+ and a terminal in this project folder. The production app has no npm runtime packages, fonts, CDNs or analytics. Wrangler is a deployment-only dev dependency.

```sh
npm test
npm install
npx wrangler login
npx wrangler d1 create loyal-dryclean
```

`npm install` resolves the Wrangler 4.x dev dependency and creates a local lockfile; commit that lockfile to your own private repo. A dependency installation/remote Wrangler deployment was not performed in the authoring environment.

Copy the returned database UUID into `wrangler.toml`, replacing `REPLACE_WITH_D1_DATABASE_ID`. Do not put personal credentials in the repository. If you use a different database name, change the `database_name` value and commands consistently.

### 2. Migrate the database

```sh
npx wrangler d1 migrations apply loyal-dryclean --local
npx wrangler d1 migrations apply loyal-dryclean --remote
npx wrangler deploy
```

Note the deployed `https://loyal-dryclean-record.<your-subdomain>.workers.dev` URL returned by Wrangler. If that name is unavailable, choose a different Worker name. The public shell contains no customer data; until the next steps, the API rejects all requests. Never enter real customer information yet.

### 3. Gate the entire production hostname with Access

Cloudflare dashboard → Workers & Pages → select the Worker → Settings / Domains & Routes → Cloudflare Access → enable on the **production workers.dev URL**. If the UI differs, create a self-hosted Access application for the exact hostname using the Zero Trust dashboard. Disable preview URLs (already set in Wrangler), and do not create unprotected custom routes. The owner's email is not supplied in the source, so choose the real email explicitly.

In Zero Trust, configure an **Allow** policy with the exact owner email, using a supported sign-in method such as email one-time PIN. Do not allow Everyone, broad email domains, bypass policies or public service-token policies. Copy the Access Application Audience (AUD) tag and team domain (e.g. `https://your-team.cloudflareaccess.com`). Configure these three values as Worker secrets:

```sh
npx wrangler secret put ACCESS_TEAM_DOMAIN
npx wrangler secret put ACCESS_AUD
npx wrangler secret put OWNER_EMAIL
```

Each command prompts for its value. Use the exact approved owner's email, not the shop's phone number. Access issuer, audience, expiry and signature are checked on every API request, and the email must match the configured owner. No client-visible API key or auth bypass exists in the production Worker.

### 4. Mandatory launch checks

1. In a private browser window, open the deployed URL. It must redirect to the Access login. A direct unsigned API request to `/api/snapshot` must never return records (401, 403 or Access login redirect is acceptable).
2. Sign in with the approved email; confirm the register shows `All changes synced`. Attempt sign-in with a different email; it must not access the application. Verify alternative routes and preview URLs cannot expose data.
3. In Settings, set actual address, hours, service rates, service turnaround times and language. No sample rate is configured.
4. Complete the release gate in TESTING.md using fictional records and a temporary/staging database first. Test actual Android/browser, airplane mode and reconnection, printer, two-device conflict, backup and restoration. Confirm bill totals and owner usability before real data.
5. Send the private URL to your friend after you have configured the real owner access. The app is not a public website.

### 5. Install on Android/iOS

In Chrome/Edge on Android: open the URL, sign in, use the browser menu → Install app / Add to home screen. On iOS Safari, use Share → Add to Home Screen; ensure the device supports IndexedDB, Service Workers and Web Locks. Use HTTPS, not `file://`. Auth must succeed before initial use. Installing the PWA does not bypass Access. If a browser refuses PWA install, use the normal browser tab.

## B. Alternative: Cloudflare Pages advanced mode

The static frontend is portable. For live App 2, use the included Pages advanced-mode `_worker.js` directory to keep API and UI same-origin. Do not deploy only `public/` and assume it can authenticate against a separate Worker. Cross-origin writes are intentionally disallowed.

```sh
npm run build:pages
```

This copies `public/` to `dist/` and adds `dist/_worker.js/index.js`, `auth.js`, `domain.js` for the authenticated API. For a dedicated Pages project, create a project in the dashboard and configure the D1 binding `DB` for production. Copy `wrangler.pages.toml` to a separate Pages project directory as its `wrangler.toml` (or use it explicitly with Wrangler's config option if supported by your installed version), replacing the database ID. Apply migration before deploying and use the same `dist/` output. If using dashboard direct upload, the CLI upload path is recommended for Functions/advanced mode:

```sh
npx wrangler pages project create loyal-dryclean-record
npx wrangler pages deploy dist --project-name loyal-dryclean-record --config wrangler.pages.toml
```

In Pages Settings, configure the D1 `DB` binding and `ACCESS_TEAM_DOMAIN`, `ACCESS_AUD`, `OWNER_EMAIL` as encrypted variables/secrets for production, and redeploy if needed. Protect the exact production `project.pages.dev` hostname with an Access application and the same owner policy; the preview-only toggle does not protect the production hostname. Disable previews or gate them separately and never bind real data to an unprotected preview. If your account cannot gate the production Pages hostname without a purchased domain, use option A. Confirm the exact AUD and team domain for the chosen Pages app. The Pages build was generated and syntax checked; the remote configuration was not tested. Option A is preferred because Cloudflare documents one-click production Workers Access.

## C. Static demo deployment (no live records)

If desired, host `public/` on Cloudflare Pages or GitHub Pages as static files; visit the root with `?demo=1`. It is a local-data demonstration only. Do not use it for actual customer records or claim D1 sync. Use the real private Worker deployment for the shop. Never upload backups, `.dev.vars`, `.env`, database files, or real customer info into a public repository.

## D. Costs and capacity (verified December 3, 2026)

Cloudflare documents D1 Free daily limits of 5 million row reads and 100,000 row writes and a 500 MB maximum per database; daily-limit exhaustion returns errors. Workers Free is limited to 100,000 requests/day; static asset billing and CPU limits depend on routing configuration. `run_worker_first=true` is deliberately used to apply security headers even to static assets. For ordinary small-shop use this should fit, but monitor dashboard usage. No permanently unchanged free price can be guaranteed. Never upgrade to paid usage without approval.

The app checks a cheap revision before fetching a full register snapshot. It avoids fetching full snapshots for every successful single-device mutation. Bootstrap and changes from a different device require a full snapshot. Per-table hard cap is 50,000 rows (returns a capacity error, not silent truncation), but practical performance/Worker CPU or response limits may arrive earlier. Review at around 5,000 orders or 20,000 items, or if load becomes slow; introduce paginated snapshots/archival before reaching the cap. No automatic deletion or archival. Backups remain portable. Free hosting is not an SLA and should not be relied on as the sole record.

Sources (official docs):
- https://developers.cloudflare.com/workers/configuration/cloudflare-access/
- https://developers.cloudflare.com/workers/configuration/routing/workers-dev/
- https://developers.cloudflare.com/cloudflare-one/access-controls/applications/http-apps/authorization-cookie/validating-json/
- https://developers.cloudflare.com/workers/static-assets/binding/
- https://developers.cloudflare.com/pages/functions/advanced-mode/
- https://developers.cloudflare.com/pages/configuration/preview-deployments/
- https://developers.cloudflare.com/d1/platform/pricing/
- https://developers.cloudflare.com/d1/platform/limits/
- https://developers.cloudflare.com/workers/platform/limits/
- https://developers.cloudflare.com/d1/best-practices/import-export-data/