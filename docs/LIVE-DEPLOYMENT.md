# Live deployment — December 3, 2026

- Worker: tldc-app; production hostname: https://tldc-app.pixelgig.workers.dev/
- Cloudflare D1: tldc-db (APAC), schema initialized by the Cloudflare query API. Verified five unconfigured sample services, zero orders and revision zero. Do not re-run the initial schema on this database. Before future Wrangler migration commands, reconcile the migration ledger with the already-applied initial SQL.
- Access: exact hostname; email OTP provider; one allow rule restricted to the connected account administrator for initial testing. The shop owner's email was not supplied. Do not assume it or grant broad access.
- Access secrets configured via the deployment API, not committed. Preview URLs disabled.
- The initial REST deployment embeds the small static frontend in an ES module because the connector cannot pass a custom asset-upload session authorization header. See scripts/build-embedded.js and scripts/deploy-entry.js to reproduce the module layout. All requests count toward Worker quotas. The original wrangler.toml supports native static assets for future deployment.
- Local API/domain suite: 10/10 passed again. Cloudflare upload and subdomain enablement succeeded; remote interactive login and mobile/browser acceptance have not been verified. An independent web checker could not open the URL.
- The SVG icon replaces the original PNGs in the imported manifest and service-worker cache. The original mobile browser smoke harness and two supplementary reference documents were not transferred during this import; the existing ZIP retains them. This does not affect the core runtime or API tests.
- Free-tier target; no paid products requested.

The repository is public. Keep credentials, customer data, backups, and private operational records out of Git. Do not enter live customer records until authenticated access and real-device acceptance have been verified.
