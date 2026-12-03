# The Loyal Dryclean — Owner Register (App 2)

**Version 1.0 · English / हिन्दी · ₹0/month target · Cloudflare Workers + D1**

A private, mobile-first register for the owner of The Loyal Dryclean. It keeps the business call-first: receive calls as usual, quickly look up the caller, record garments and quoted prices, track work, and collect payment. No chatbots, automated customer messages, third-party analytics, payment gateways, or paid services.

This is a complete implementation candidate with source, migration, deployment instructions and automated API/domain tests. It is not a claim that a remote production installation, independent security audit, or real-device acceptance test has already been completed.

## Quick demo (no Cloudflare account)

Install [Node.js 22+](https://nodejs.org/) on a computer. Extract the ZIP and open its folder in a terminal:

```sh
npm run demo
```

Open **http://127.0.0.1:8788/?demo=1** in a current browser. No dependencies need to be installed for this command. The demo has its own IndexedDB database, sample services with blank rates, and no preloaded customer data. Enter fictional customers and quoted test prices. Demo calls and WhatsApp sends are disabled; it never accesses D1. Avoid entering actual personal information in the demo. Keep the terminal open while using the demo.

## Current production routes

Public website: https://tldc.pages.dev/ · Private owner register: https://tldc.pages.dev/admin/. The Pages version uses application-owned login, not Cloudflare Access. See [current deployment and initial owner enrollment](docs/LIVE-DEPLOYMENT.md). The legacy deployment instructions below are retained for reference.

## Legacy deployment

Follow [docs/DEPLOY.md](docs/DEPLOY.md) in order. You need a free Cloudflare account, an approved owner email address, and a D1 database ID. The recommended deployment serves static assets and the authenticated API from the same free `workers.dev` host. A Cloudflare Pages advanced-mode build is also included. The static frontend alone can be served on Pages/GitHub Pages for demo purposes; live private data requires the same-origin authenticated Worker/Pages Function.

| Configured | Value |
|---|---|
| Shop | The Loyal Dryclean |
| Phone | +91 9266835243 |
| City/address | Blank, editable in Settings |
| Business hours | Blank, editable in Settings |
| Rate card | Five sample services, all rates unconfigured |
| App languages | English and Hindi, switchable |
| Billing | INR, integer paise; order receipt, not a GST tax invoice |
| Time display | Asia/Kolkata (IST) |
| Branding | Original generic hanger icon, replaceable |

The sample turnaround times are suggested editable placeholders, not promises to customers. Set actual rates and turnarounds with the owner before using real orders. Shop defaults are in `public/domain.js` and seed values in `migrations/0001_initial.sql`. Update both before initial migration if desired; subsequently use the Settings UI, not SQL edits. Replace the icon files and CSS variables for branding. The user's two image attachments were not accessible to this build; they are not included or reproduced.

## Daily use

1. Open the private URL and sign in through Cloudflare Access on the owner's screen-locked phone. Install the PWA from the browser menu if available.
2. From Settings, enter the real address, hours, service prices and turnaround times. You can also add custom services; deactivate rather than delete old services.
3. Tap **New order**. Enter the phone number. A returning customer is selected automatically when the normalized number matches. Add services, quantities and a quoted price if necessary. Review the suggested due date and physical garment count (estimated for piece-based lines; edit it for other units). Save.
4. Use one-tap sequential status changes: Booked → Picked up → In process → Ready → Delivered. Delivery and payment status are independent. Filter or search orders, and look up customer history/address/care notes.
5. Open **Khata** for outstanding orders, record partial/full cash or UPI payments, or reverse incorrect payments with a reason. A reversal is a ledger entry, not a bank refund. For an incorrect saved bill, reverse existing payments as appropriate, cancel an open order, then enter a corrected order. Delivered orders cannot be cancelled from this version; use an auditable manual correction process if needed.
6. Use **WhatsApp bill** or **WhatsApp ready** to open a prefilled draft. Review and send manually in WhatsApp. No automatic messaging or delivery guarantee. Print a receipt or bag tag through the browser's print/share service; actual printer compatibility must be verified. Printing supplies are not free.
7. Check the sync banner. Offline edits are queued durably in IndexedDB; first successful login and initial download require internet. If reopened without connectivity, explicitly select trusted-device offline mode. Sync resumes on reconnection when the app is open; otherwise tap ↻. Always export a backup before clearing data or changing devices.

## Project structure

```text
loyal-dryclean-record/
  public/                  static bilingual frontend, PWA shell and icons
    index.html             entry point
    app.js                 user interface and forms
    style.css              responsive, print and accessibility styles
    domain.js              shared validations, accounting and mutation reducer
    store.js               IndexedDB, durable queue, API client and exports
    sw.js                  shell-only offline service worker
    manifest.webmanifest   PWA metadata
  src/
    worker.js              authenticated D1 API and asset routing
    auth.js                signed Access JWT verification
  migrations/
    0001_initial.sql       normalized schema and unconfigured sample services
  scripts/                 demo server and optional Pages build
  tests/                   SQLite adapter, API/domain tests, browser smoke test
  docs/                    deployment, data contract, security/recovery and QA
  wrangler.toml            Worker deployment configuration
  wrangler.pages.toml      optional Pages configuration
  package.json             scripts and deployment tool dependency
```

## Tests

```sh
npm test                    # no npm install required; Node 22+ with node:sqlite
npm run build:pages         # no npm install required; produces dist/
```

Optional browser smoke test on a computer:

```sh
python -m pip install playwright
python -m playwright install chromium
# Use python tests/browser-smoke.py for Playwright-managed Chromium.
# Or use a Linux system Chromium:
CHROMIUM_PATH=/usr/bin/chromium python tests/browser-smoke.py
```

On Windows PowerShell, use `$env:CHROMIUM_PATH = 'C:\path\to\chrome.exe'` before the Python command. The test-only server binds to loopback, uses in-memory SQLite and a synthetic identity, and is never part of the production deployment. Do not expose it publicly.

See [docs/TESTING.md](docs/TESTING.md) for results and release gates, [docs/DATA-CONTRACT.md](docs/DATA-CONTRACT.md) for the shared schema/API, and [docs/SECURITY-RECOVERY.md](docs/SECURITY-RECOVERY.md) for security, offline behavior, conflicts and backups.

## Scope and limits

- Designed for a single local shop and one approved owner identity. Multiple devices are possible but simultaneous edits are conservatively rejected at a global revision boundary; no automatic conflict merges. Start with one primary device.
- No public customer site, callback API, or Telegram bot in App 2. Compatible tables are ready for a future separate app. Do not expose this private API to customers.
- No live caller-ID interception; manual search/paste only. No GST calculation, statutory invoice, expense accounting, stock management, automated reminders or receipt PDF generation beyond browser printing.
- Browser storage is not a backup and is not app-level encrypted. The offline mode assumes the owner controls the device and its OS lock. See security notes.
- Free plans can change; retain the Workers Free plan, do not enable metered add-ons or a paid custom domain. D1 quotas can cause sync failures. See deployment guide for current documented limits and capacity considerations.