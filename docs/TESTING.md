# Test report and release gates

Build: 1.0, December 3, 2026. Node v22.16.0. All tests use fictional data.

## Executed in the authoring environment

- `node --check` on frontend JavaScript and Worker modules: passed.
- `npm test`: **10 passed, 0 failed**. Tests exercise shared domain code and the actual Worker handler with a transaction-capable local SQLite adapter. JWT tests generate a real RSA signing key and test signature, issuer, audience, expiry, approved email and missing configuration. They do not contact a real Cloudflare Access account.
- `npm run build:pages` and `node --check dist/_worker.js/index.js`: passed. No remote Pages deploy.
- `python tests/browser-smoke.py`: **blocked before first page render** by Chromium environment policy (`net::ERR_BLOCKED_BY_ADMINISTRATOR` when navigating to loopback). Included for execution on a normal developer computer. Do not interpret as a successful visual or end-to-end test; the browser UI, service-worker offline behavior and printer are not fully verified here.

## Acceptance matrix

| Requirement | Evidence / status |
|---|---|
| Integer-paise arithmetic, kg fractional units, invalid amount rejection | Automated pass |
| Transactional new customer/order/items/payment | Automated pass |
| Exact retry idempotency, different-payload rejection | Automated pass |
| Rollback on item collision | Automated pass |
| Concurrent stale revision conflict | Automated pass |
| Signed JWT validation, origin protection, unknown route denial | Automated pass; verify live Access policies |
| Historical rates, partial payment, reversal, status transitions | Automated pass |
| Offline mutation replay and JSON round-trip | Automated pass at pure logic level; browser IndexedDB and service worker drill pending |
| Local SQLite backup restoration and integrity check | Automated pass; real D1 remote restore pending |
| Bilingual mobile UI and no overflow at 360px | Implemented; browser smoke test blocked |
| 20-second repeat order entry | Design target only; time actual owner on phone |
| WhatsApp manual draft, bill and tag printing | Implemented; real-device/manual test pending |
| Live Worker/D1/Pages deployment | Pending owner account, D1 binding, email and Access setup |
| ₹0/month | Architecture uses eligible free tier; verify plan and dashboard usage |
| Standalone App 2 and future shared schema | Implemented and documented; App 1 not built |

## Manual release checklist (must complete before real data)

- [ ] Run `npm test`, `npm run build:pages`, then browser smoke test on a computer. Resolve any failures.
- [ ] Deploy against a test D1 database; configure owner-only Access. Check unsigned/unauthorized APIs fail closed and all possible hostnames are protected. Test owner logout/relogin and expired session.
- [ ] On owner's actual phone (360px–430px width), verify tap targets, readable fonts, scroll, keyboard, language switching, and PWA install. Set address and actual rates; verify blank rate cannot silently become zero. Try new/returning customer, care notes, and an urgent pickup.
- [ ] Measure five typical repeat-customer orders with configured rates. Median and representative target ≤20 seconds; simplify if owner struggles. Test new customer separately.
- [ ] Save test orders with multiple line items, kg fractions, discount and delivery charge; compare receipt arithmetic. Change rate card and verify earlier bills unchanged. Record part payment, settle, reverse, cancel after refund; check Khata. Verify all sequential statuses and Delivered with balance still due.
- [ ] Start online, finish initial sync, enable airplane mode, save a test order, close/reopen app, choose trusted offline mode, confirm order and pending count. Reconnect and sync. Confirm exactly one remote order. Repeat after a network interruption during request; confirm no duplicate payment. Clear browser cache only after exporting/syncing.
- [ ] Two devices: load same revision, create conflicting changes; second must stop with conflict rather than overwrite. Export pending queue before discarding; re-enter only missing work.
- [ ] Test WhatsApp bill and ready message with a test number you control; confirm draft opens, no auto-send. Test print preview and actual printer with correct paper size. Verify receipt says non-GST tax invoice.
- [ ] Export JSON and CSV, check CSV opens correctly and file is protected. Rehearse D1 SQL export/import into a new database, verify counts/totals and recovery; do not touch live data. Test sign-out clears local copy.
- [ ] Review privacy and retention with owner. Confirm free Workers/Access plan and no billable add-ons. Start on one primary device and keep paper fallback until pilot succeeds.
- [ ] Obtain owner approval to switch to real orders and remove fictional pilot data by binding a fresh migrated production D1 database. Never use direct SQL deletes on live data.