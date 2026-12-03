# The Loyal Dryclean — Brand identity guidelines

**Version 1.0 | 3 December 2026**

![Master logo](../01-Master-Logo/logo-master-1024.png)

## 01 / Identity foundation

### Brand introduction

The Loyal Dryclean (TLDC) is a neighbourhood laundry, dry cleaning and garment-care business in New Ashok Nagar, Delhi. Brand descriptor: Laundry & Dry Cleaning. Tagline: Good care for the clothes you love.

### Personality and values

Trustworthy, clean, attentive, approachable and professional. Ocean blue expresses reliability; persimmon orange adds warmth. The mark is intentionally free of clip art and decorative effects.

### Approved artwork

The supplied raster board is the definitive visual reference. This master is a vector reconstruction using hand-drawn cubic paths and fitted Inter Display type. No original editable file was supplied. Approve the reconstruction before permanent applications.

## 02 / Construction and proportions

### Symbol geometry

The hanger is two orange shapes, the forward-leaning L is one ocean-blue shape, and the two fabric waves are separate orange and ocean-blue shapes. The intervening negative spaces are transparent. Preserve all curves and proportions. The small symbol omits the middle wave to reduce crowding.

### Wordmark and lockup

The canonical horizontal canvas is 900 x 310. Wordmark width is 550 units; symbol artwork occupies approximately 252 x 245 units. A thin vertical divider separates symbol and text. The two stacked word lines use matching fitted widths. Descriptor and tagline remain separate groups.

### Clear space

Reserve at least 0.12 times the visible symbol height around any lockup, including beyond the SVG canvas if necessary. For the master this is approximately 30 design units. Do not treat the file viewBox as the required clear space.

### Minimum recommended sizes

Digital: full tagline lockup 400 CSS px; descriptor 240 px; compact 128 px; standalone symbol 32 px; simplified favicon 16 px. Print: full lockup 75 mm; descriptor 50 mm; compact 30 mm; mark 12 mm. These are design recommendations, not physically verified thresholds; use the proof sheet and enlarge if unreadable.

## 03 / Colour system

### Primary and supporting colours

Use exact sRGB hex values. White, mist blue, soft linen and slate are supporting colours. Black, grayscale and white are functional reproduction variants. No gradients or shadows.

### Print conversions

ICC: FOGRA39L Coated, relative colorimetric intent. The CMYK values are LittleCMS conversions from sRGB, rounded to 0.1%. The CMYK PDF uses Ghostscript with the same target profile and includes an output intent; renderer rounding or conversion differences may occur. It is not certified PDF/X. Ask the printer to confirm stock, ink limits and required profile; proof before production.

### Dark and light surfaces

On white or pale backgrounds use the full-colour mark. On ocean blue use the solid white lockup for maximum contrast; the white/orange variant is for larger applications only. Avoid orange small text on blue. Do not put a complex photograph behind the logo.

| Colour | HEX | RGB | CMYK % (FOGRA39L) |
|---|---|---|---|
| Ocean blue | `#123B58` | 18, 59, 88 | 93.3, 49.4, 11.0, 64.7 |
| Persimmon orange | `#C34227` | 195, 66, 39 | 0.0, 86.3, 93.3, 21.6 |
| Pure white | `#FFFFFF` | 255, 255, 255 | 0.0, 0.0, 0.0, 0.0 |
| Mist blue | `#EAF4F7` | 234, 244, 247 | 8.6, 3.9, 4.7, 0.0 |
| Soft linen | `#F8F6F1` | 248, 246, 241 | 3.9, 3.1, 6.3, 0.0 |
| Slate | `#50616C` | 80, 97, 108 | 69.8, 47.5, 39.6, 34.5 |

## 04 / Type and logo selection

### Typography

Production wordmark: Inter Display ExtraBold 800; descriptor: SemiBold 600 with tracking; tagline: Medium Italic 500. Use Inter for brand communications, with Noto Sans Devanagari as a suggested Hindi option. Inter is SIL OFL 1.1; install separately. Outlines prevent font substitution; the live-type source may differ visually.

### Variant system

Primary: full horizontal with both descriptor and tagline. Header: descriptor-only or compact with no small text. Stacked: tall formats. Wordmark: narrow brand text areas; lettermark: secondary internal label. Symbol: avatars and favicons. Outline: large single-colour specialty applications.

### Correct usage

Use supplied paths, maintain aspect ratio, preserve clear space, choose contrast-appropriate variant, and keep wordmark spelling as The Loyal Dryclean.

### Incorrect usage

Do not stretch, rotate, recolour arbitrarily, change type, add shadows, outlines to the primary, gradients or unrelated icons. Do not crop essential artwork, add unverified claims, or use the full lockup as a tiny avatar.

## 05 / Application icons and profiles

### PWA and favicon

Use favicon.svg or the multi-size ICO; 16 px uses the simplified symbol. Standard icons have an ocean-blue square background. Maskable icons use a full-bleed background; essential artwork must fit inside a centered circle with radius 40% of the canvas. Monochrome uses a transparent background and a single alpha silhouette.

### Android adaptive icons

Foreground and background are separate 108 dp layers; essential mark is contained inside the central 66 x 66 dp viewport. Native XML resources are provided as starter assets; Android build and launcher tests remain required.

### Social cropping

Use shared square profile PNGs for uploads; circle files are previews, not required upload formats. Central essential content fits in a circle. Google recommends 720 x 720, and a JPEG is supplied; YouTube banner 2560 x 1440 keeps artwork in the central safe region. LinkedIn company cover uses 1512 x 256 per its official help result. Facebook 851 x 315 and WhatsApp 1200 x 630 are suggested designs, not verified current requirements. Google cover is a branded concept, not a shop photo; actual imagery may be preferable. Check the platform crop preview before saving.

## 06 / Website and print production

### Website integration

Use the header SVG at about 148–240 CSS px, and compact SVG at 128–180 px on mobile. Preserve the existing call-first website flow. Use the footer or solid white reversed version as appropriate. Link favicon files and merge the owner manifest with its current settings. See developer instructions.

### Print reproduction

Use RGB vector PDF/SVG/EPS for signage workflows that request them; use FOGRA39L CMYK PDF when the vendor confirms that profile. For garment bags, labels and uniforms use the simplest high-contrast lockup. For thermal receipts use the black compact artwork or 384 px one-bit PNG (203 dpi metadata). For stamps use the simplified black mark.

### Embroidery and proof

The simplified monochrome symbol is digitization reference only, not a stitch program. A specialist must determine thread count, stitch density and minimum gap. Print the physical-size proof PDF at 100% and inspect. The 4096 px print PNG has 300 dpi metadata, not infinite resolution; use vector for large signage.

### Rights and handoff

Artwork derived from supplied reference; no competitor graphics used. No trademark clearance or exclusive-rights guarantee. Maintain the canonical master and avoid independent regenerations. Keep the manifest and changelog updated for future versions.

## Source and verification links

- Approved reference supplied by owner (raster board).
- https://tldc.pages.dev/
- https://web.dev/articles/maskable-icon
- https://developer.android.com/develop/ui/compose/system/icon_design_adaptive
- https://support.google.com/youtube/answer/10456525
- https://www.linkedin.com/help/linkedin/answer/a563309
- https://support.google.com/business/answer/6103862
- https://github.com/rsms/inter

Checked 3 December 2026. Platform upload interfaces may change.
