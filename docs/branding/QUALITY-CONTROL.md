# Quality control — TLDC v1.0

Automated checks cover actual PNG/JPEG/WebP/ICO formats and decodability, named dimensions, selected source aspect ratios, SVG XML/viewBox and path-only production lettering, forbidden embedded raster/external links/scripts, duplicate IDs, PDF drawing objects and absence of embedded raster in vector PDFs, EPS headers, XML/JSON parsing and manifest staging references. File-level SHA-256 values are in `12-Developer-Integration/asset-manifest.json`.

**Initial file scan:** 294 files, 294 pass; 100 direct source aspect-ratio checks.

- maskable-192: PASS — Essential artwork radius 0.318 of canvas; limit 0.400
- maskable-512: PASS — Essential artwork radius 0.321 of canvas; limit 0.400
- profile-320: PASS — Essential artwork radius 0.378; circular crop limit 0.500
- profile-512: PASS — Essential artwork radius 0.378; circular crop limit 0.500
- profile-800: PASS — Essential artwork radius 0.378; circular crop limit 0.500
- profile-1024: PASS — Essential artwork radius 0.378; circular crop limit 0.500
- profile-1080: PASS — Essential artwork radius 0.378; circular crop limit 0.500
- android-foreground: PASS — Foreground bounds 182 x 178 on 432px; maximum 264px
- ico-multisize: PASS — [(16, 16), (32, 32), (48, 48), (64, 64), (96, 96)]
- cmyk-vector-output-intent: PASS — 72 paths/drawing objects; no raster images; ICC output intent and CMYK fill operator present
- 05-Favicon-Pack:icon-192.png: PASS — /admin/icons/icon-192.png -> 06-PWA-App-Icons/standard/icon-192.png
- 05-Favicon-Pack:icon-512.png: PASS — /admin/icons/icon-512.png -> 06-PWA-App-Icons/standard/icon-512.png
- 06-PWA-App-Icons:icon-192.png: PASS — /admin/icons/icon-192.png -> 06-PWA-App-Icons/standard/icon-192.png
- 06-PWA-App-Icons:icon-512.png: PASS — /admin/icons/icon-512.png -> 06-PWA-App-Icons/standard/icon-512.png
- 06-PWA-App-Icons:icon-maskable-192.png: PASS — /admin/icons/icon-maskable-192.png -> 06-PWA-App-Icons/maskable/icon-maskable-192.png
- 06-PWA-App-Icons:icon-maskable-512.png: PASS — /admin/icons/icon-maskable-512.png -> 06-PWA-App-Icons/maskable/icon-maskable-512.png
- 06-PWA-App-Icons:icon-monochrome-192.png: PASS — /admin/icons/icon-monochrome-192.png -> 06-PWA-App-Icons/monochrome/icon-monochrome-192.png
- 06-PWA-App-Icons:icon-monochrome-512.png: PASS — /admin/icons/icon-monochrome-512.png -> 06-PWA-App-Icons/monochrome/icon-monochrome-512.png
- 12-Developer-Integration:icon-192.png: PASS — /admin/icons/icon-192.png -> 06-PWA-App-Icons/standard/icon-192.png
- 12-Developer-Integration:icon-512.png: PASS — /admin/icons/icon-512.png -> 06-PWA-App-Icons/standard/icon-512.png
- 12-Developer-Integration:icon-maskable-192.png: PASS — /admin/icons/icon-maskable-192.png -> 06-PWA-App-Icons/maskable/icon-maskable-192.png
- 12-Developer-Integration:icon-maskable-512.png: PASS — /admin/icons/icon-maskable-512.png -> 06-PWA-App-Icons/maskable/icon-maskable-512.png
- 12-Developer-Integration:icon-monochrome-192.png: PASS — /admin/icons/icon-monochrome-192.png -> 06-PWA-App-Icons/monochrome/icon-monochrome-192.png
- 12-Developer-Integration:icon-monochrome-512.png: PASS — /admin/icons/icon-monochrome-512.png -> 06-PWA-App-Icons/monochrome/icon-monochrome-512.png
- svg-locked-master-colours: PASS — Exact two production HEX colours
- master-alpha: PASS — Contains both transparent and opaque pixels

## Visual and production limits

Master and board visually inspected; all six guideline pages rendered and reviewed. The 16 px favicon is a simplified mark; tiny-size recognition is subjective and should be confirmed on actual browser/device. CMYK profile conversion is not a physical print proof or PDF/X certification. EPS header and vector provenance checked, not opened in Illustrator. Native Android build, installed PWA icon update and social upload previews were not tested. No proprietary AI or DST embroidery file, optional photoreal mockups, trademark clearance or site deployment. The approved raster was reconstructed; final owner approval of exact geometry and typography remains recommended before irreversible applications.

No automated failures recorded in the implemented checks.
