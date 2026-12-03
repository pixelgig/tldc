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
