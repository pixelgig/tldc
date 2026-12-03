# TLDC production deployment

- Public hostname: https://tldc.pages.dev/
- Owner area: https://tldc.pages.dev/admin/ (the shorter /admin redirects to /admin/).
- Production Pages Functions bind the existing tldc-db D1 database. Preview has no database binding; fail-open is disabled.
- Application authentication uses private username/password, PBKDF2-SHA256 with a unique salt, expiring hashed session tokens, HttpOnly/Secure/SameSite cookies, same-origin request validation and throttling. Email is an optional contact field, not verified recovery. Password change requires the current password and revokes all sessions.
- The owner auth tables and actual rate-card migration have been applied. No initial owner credentials were stored because the connector blocked credential-provisioning operations. The API fails closed until a real owner account is provisioned.
- Run npm install and npm run owner:setup from an authenticated Wrangler environment to create a single owner interactively (never put passwords on command lines or in Git). Or use npm run owner:setup -- --setup-link for an expiring one-use enrollment URL. Neither route changes an existing owner.
- Direct Pages upload embeds the static frontend in the Worker to avoid a separate asset-upload authorization requirement. Native Pages build is available via npm run build:pages. No paid products requested; billing-read permission unavailable.
- Cloudflare reported successful production deployment. Independent browser and authenticated end-to-end checks remain pending. Do not enter real customer records until these pass.
- Legacy Worker deployment is retained for rollback until the Pages owner login is verified. Do not share the legacy URL.
- Initial SQL was applied via Cloudflare query API. Reconcile the Wrangler migration ledger before running future migration commands; do not re-run initial SQL.
- Repository is public: never commit credentials, hashes, customer records or backups.
