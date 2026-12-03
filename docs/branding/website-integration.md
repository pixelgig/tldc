# TLDC website / owner PWA integration

Target: https://tldc.pages.dev/ and https://tldc.pages.dev/admin/. The public page was inspected for its existing name, tagline and header/footer structure; the private application and repository were not inspected. This is a file delivery, not a live deployment.

## Stage in the existing static public directory

- Copy `04-Website-Assets/svg/*` into `assets/brand/`. PNG/WebP are optional fallbacks in the same directory.
- Copy `05-Favicon-Pack/*` to the public root, keeping names. `site.webmanifest` is for the public site.
- Copy the PNG files from `06-PWA-App-Icons/{standard,maskable,monochrome}/` into `admin/icons/` (flatten the directories). Copy `06-PWA-App-Icons/admin.webmanifest` to `admin/manifest.webmanifest`.
- Link `/admin/manifest.webmanifest` only in the admin HTML. Preserve existing manifest identity, start URL, scope and service worker if already installed; merge icon entries instead of replacing blindly. If the admin assets use a different path, change the manifest accordingly. A public manifest references the same static icons; alternatively copy them to a public icons path and update both manifests.
- Add `favicon-integration.html` tags to the public document head; use only one active manifest per page. On the admin page use its own manifest, and same favicon tags if desired.

## Responsive header

```html
<a class="brand-link" href="/" aria-label="The Loyal Dryclean home">
  <picture>
    <source media="(max-width: 600px)" srcset="/assets/brand/logo-header-compact.svg">
    <img src="/assets/brand/logo-header.svg" width="900" height="272"
         alt="The Loyal Dryclean" class="brand-logo">
  </picture>
</a>
```

```css
.brand-logo { display:block; width:clamp(148px, 21vw, 240px); height:auto; }
@media(max-width:600px) { .brand-logo { width:clamp(128px, 37vw, 180px); } }
```

Reserve sufficient vertical space (typically 45–75px); test at 320, 375, 768 and 1440 CSS px, preserving call-first navigation. Use `logo-footer.svg` at 180–240px on light surfaces, `logo-white.svg` on dark. Use `logo-primary.svg` at 400px+ if tagline is intended to be read. Never force width and height independently. Keep the existing call/WhatsApp actions and rates intact. Use a visible text name alongside a symbol-only logo where useful for accessibility.

## Admin PWA checks

Check 192/512 PNG requests return HTTP 200 with correct MIME type; run browser DevTools Application > Manifest and verify all icons, including maskable preview. Confirm service worker cache versioning, installed app icon refresh and authentication flow. The assets do not add or alter authentication, permissions, service workers or owner access. The provided Android resources are native starter resources, not compiled/tested APK assets.

## Deployment

Review the vector recreation, commit only chosen assets, test in preview, then deploy using the project's current Cloudflare Pages process. No credentials are needed for asset generation. No live site changes were performed.

References checked 2026-12-03: https://tldc.pages.dev/ ; https://developer.mozilla.org/en-US/docs/Web/Progressive_web_apps/How_to/Define_app_icons ; https://developer.android.com/develop/ui/compose/system/icon_design_adaptive .
