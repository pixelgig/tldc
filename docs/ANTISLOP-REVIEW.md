# TLDC Anti-Slop design review (2026-12-03)

Sources:
- https://github.com/miqdadbadjuber/anti-slop/blob/main/antislop.md (74123d98c9b73107dedd3cc3a6556d55421f9512)
- https://github.com/miqdadbadjuber/anti-slop/blob/main/skills/antislop-ui/SKILL.md (37169170ba8a2dc39ebc1d30eb32e0d22d23ee4b)

Mode: during, assumed from the explicit task to optimize, not a saved user mode. The project is not installing the skills globally or modifying AGENTS.md. These notes record the agent's design decisions, not a user-authored DESIGN.md.

## Design Read
Public: neighbourhood laundry tariff and contact site for customers in New Ashok Nagar. Printed shop tariff-inspired typography and rules, ENERGY 2 / RHYTHM 2 / MOTION 1.
Admin: one-handed phone-order register for the shop owner, ENERGY 1 / RHYTHM 2 / MOTION 1.

Reasons (R-31):
- Palette: deep shop green for actions and tariff headings; a restrained red accent for the genuine ₹70 wash-and-fold rate; paper and ink neutrals from the printed card.
- System sans-serif: clear rupee figures and Devanagari readability without font downloads. Bold price typography echoes the supplied printed rate card.
- Public composition: call and rate card before anything else; flat ruled service lists communicate prices more quickly than decorative feature cards.
- Admin composition: new order and caller lookup before compact real counts; ready orders precede upcoming work. Real status labels retain meaning.
- Spacing: larger gaps between different tasks, compact rows within a tariff or order group. Buttons and fields use restrained radius; only native dialog elevation uses shadow to separate foreground.
- Text wordmark instead of an invented logo, no new generated assets. Existing PWA utility icon is unchanged.
- Fixed light theme is intentional for the supplied print-card identity and legibility during shop operations. No dark toggle was requested; no second theme is shipped.
- No generic FAQ, testimonials, open-now claims, or fabricated turnaround estimates. Shoe billing unit remains unconfirmed.
- No motion except pressed feedback, with reduced-motion support; no decorative arrows/dots.
- Public draft action provides a preview link and announces that nothing has been sent. The public site never submits customer details or reads D1.
- Existing D1, authentication and admin enrollment are unchanged.

## Delivery gate
Branch is a candidate, not a certified production release.
R-02: edited UI text has no em dash; source scan required.
R-03/R-25/R-32/R-34/R-39: responsive/focus/contrast/theme checks required; full browser and device coverage not yet certified.
R-17/R-18/R-23/R-28/R-36/R-38: real prices and shop details, no fabricated testimonials or FAQ, text wordmark. Unconfirmed service durations and shoe billing unit explicitly unknown.
R-24/R-26/R-27: navigation and draft/filter logic implemented; test browser interactions before promotion. Admin empty states include next actions.
R-35: run build and regression tests plus browser click-through; never claim full PASS from source inspection alone. Actual shop-owner login remains untested because enrollment was postponed at user request.
R-40: no new image assets, no external scripts/fonts/analytics, no claimed Core Web Vitals. Verify mobile layout before promotion.
Purpose gates and dials: decisions documented above; no glass, glow, looping motion, decorative badge, feature grid or fake metrics.
Keep main and the production Pages deployment unchanged unless release gates are verified.

## Verification evidence (2026-12-03)

Runtime candidate commit: 410cfc2991c887032e7504ef7d8ee6ecd71241e0.
GitHub Actions run: https://github.com/pixelgig/tldc/actions/runs/47147679741
Preview: https://bebefab1.tldc.pages.dev/ (isolated preview, no D1 binding).
Cloudflare confirms preview deployment success. Production canonical deployment remained dbc4121a-0a41-4c8e-8ad5-6d133add2e56.

- PASS: 13 Node tests, 0 failures; Pages build passed.
- PASS: Chromium smoke test completed; no uncaught page errors.
- PASS: no document overflow on public EN/HI at 320, 360, 390, 768 and 1280 px.
- PASS: navigation to rate card, enquiries and shop location; 26 service rows, two saree variants, five weight-based laundry entries; empty search state; clear/reset; Hindi search.
- PASS: all three WhatsApp draft types generate encoded URL with entered text and explicit unsent state; editing invalidates stale draft. No real messages or calls sent.
- PASS: admin login renders, unauthenticated snapshot rejected with 401; demo new order and bill estimate, caller lookup, five navigation destinations, Escape closes order detail, Hindi toggle; no overflow in exercised admin views.
- PASS: 23 independent source/simulated DOM checks; representative measured contrast ratios range from 6.20:1 to 13.58:1. This is not a complete contrast audit across all states.
- PASS: no generated hero asset, no third-party scripts/fonts, no fabricated performance scores or reviews. Real-user Core Web Vitals not measured.
- LIMITATION: first CI browser install failed due to outdated Playwright/runner compatibility; second run passed on Ubuntu 24.04 and Playwright 1.65.2.
- LIMITATION: npm reported 3 high-severity dependency advisories during dev-tool installation. Exact affected packages and remediation have not been verified; no production client dependency was introduced.
- NOT VERIFIED: live authenticated owner account, password/email workflow, all individual admin controls and states, actual Android/WhatsApp handoff, complete keyboard/focus and accessibility audit.

R-35 and full C-4 delivery gate remain incomplete. Do not claim a clean Anti-Slop delivery gate or promote the full candidate to production based on these smoke tests alone. The preview is for testing only.
