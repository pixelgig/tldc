# Website integration (not deployed)
Existing site: https://tldc.pages.dev/ ; owner: /admin/ . Public page inspected, actual repository not edited.
1. Copy 04-Website-Assets/svg/* to /assets/brand/ in the public deployment. Preserve SVG aspect ratios.
2. Copy 05-Favicon-Pack favicon files and site.webmanifest to web root. Paste favicon-integration.html into the public <head>.
3. Copy PWA standard, maskable and monochrome PNGs into /admin/icons/ (flatten folders). Put 06-PWA-App-Icons/manifest.webmanifest at /admin/manifest.webmanifest. Link it only on the owner app. Preserve existing auth, scope, start URL and service worker; merge rather than blindly overwrite existing manifest.
4. Test mobile header, dark footer, accessible alt text, icon install and cache refresh. No changes to call-first flow, telephone or site navigation are required.

```html
<picture>
 <source media="(max-width: 640px)" srcset="/assets/brand/logo-header-compact.svg">
 <img class="brand-logo" src="/assets/brand/logo-header.svg" alt="The Loyal Dryclean" width="320" height="103">
</picture>
```
```css
.brand-logo {display:block;width:clamp(180px,30vw,320px);height:auto;max-width:100%;}
@media(max-width:640px){.brand-logo{width:180px;}}
```
Use the full mascot artwork for large brand placements, not a small navigation bar. Review logo spelling and visual tracing before publishing. Do not overwrite older L-and-hanger assets until this edition is approved.
