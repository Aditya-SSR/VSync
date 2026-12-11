# Nothing-style UI: font research for VSync (Compose, minSdk 24)

Date of research: 2026-12-09. All font files were downloaded for measurement into
`C:\Users\saira\AppData\Local\Temp\claude\s\099829855280\scratchpad\fonts\` (not in the project).
Sizes below are KiB (1 KiB = 1024 B) measured from the real files. "deflate" is zlib level 9 of the
file, i.e. a good estimate of what the APK zip actually adds.

Project facts checked in `app/build.gradle.kts`: `minSdk = 24`, `compileSdk = 37`,
Compose BOM `2026.09.00`, `material3:1.5.0`.

---

## TL;DR (final recommendation)

| Role | Primary pick | Fallback pick |
|---|---|---|
| Display / dot font (big numerals + screen titles only) | **Doto** (Google Fonts, OFL), pinned to `ROND=100`, `wght` 700-900 | **Geist Pixel Circle** (Vercel, OFL). Pixel-grid alternative if you want a very small file: **Departure Mono** |
| Mono label / data font (caps labels, course codes, times) | **Geist Mono** (OFL) | **Space Mono** Regular + Bold (OFL, static, oldest and most battle-tested) |
| Readable body (course titles, faculty names, long text) | **Geist** sans (OFL) | System default (Roboto) = zero KB |

Do NOT bundle Nothing's own fonts (Ndot 55/57, NType 82, Lettera Mono LL): they are proprietary /
commercially licensed (details in section 1).

Total APK cost of the primary stack if you ship static, Latin-subset instances: about 6 + 19 + 17 KB
= roughly 42 KB deflated (about 98 + 36 + 34 = 168 KB raw). Even unsubset variable files are only about
16 + 87 + 85 = roughly 190 KB deflated.

---

## 1. What Nothing actually uses, and whether you may bundle it

### What they use (evidence)

| Face | Role at Nothing | Evidence |
|---|---|---|
| **Ndot 55** | Dot-matrix display. Per the (unofficial) brand wiki: for the Nothing logotype and product names only, "Do not use NDot for text outside of the logo & product names." | nothing.wiki brand reference |
| **Ndot 57** | Slightly tighter dots, lowercase tweaks (a, e, f, s). Used for body text on nothing.tech in 2021 / early 2022, now deprecated per the wiki; still shows on the site in places | nothing.wiki brand reference; nothing.community thread "ndot57: the Nothing Typeface" |
| **NType 82** (Headline / Regular / Mono) | Custom grotesque. Headlines, body, preamble. NType 82 Mono for body and preamble (7.5-15 pt max) | nothing.wiki; Fonts In Use "Nothing Phone": "NDot, NType 82 and NType 82 Mono, made by Seventy Agency with Colophon Foundry", used across "brand packaging, web and the Nothing Phone user interface" |
| **Lettera Mono LL** | Small/legal/spec text, 5-10 pt, "never used at display sizes", tracking 0. Third-party licensed face by Lineto, designed by Kobi Benezri (2008), adapted from Josef Muller-Brockmann's 1968 Olivetti typewriter design | nothing.wiki; Fonts In Use ("a licensed face from Lineto, not part of the custom set") |
| Nothing OS 3.x | Refined type system, Ndot used far more sparingly (mostly clock/widgets/settings titles), user-selectable Inter alongside Roboto; large community backlash about losing Ndot. | 9to5Google / Beebom / nothing.community threads. I could not find an official Nothing statement that names any new typeface for Phone (3) or OS 4/5. Treat "new fonts in OS 3.x" as unverified. |

Colour note from the same unofficial wiki: Nothing red "N-Red" is `#C8102E`; widget red used in Nothing OS is `#D71920` (listed as an alternative, not official).

### Licence status: NOT redistributable

I could not find any open or redistributable licence for any of the four Nothing fonts, and found
strong signals that they are proprietary:

- **Ndot / NType**: Fonts In Use: "Designed in 2021 for exclusive use by tech company Nothing" (Colophon listed as foundry). The community-maintained GitHub repo `xeji01/nothingfont` that hosts copies shows no licence file and states only: "NOTHING Tech. All Rights Reserved." There is no official download; people extracted the file from nothing.tech's page source (nothing.community thread). The nothing.wiki page offers OTF/WOFF downloads but states it is unofficial, publishes no licence terms, and tells readers to contact Nothing for legal/commercial use.
- **Lettera Mono LL**: a commercial Lineto typeface. Lineto's EULA requires buying a licence; it says designers/agencies using Lineto fonts for client work need an appropriate licence, and sales@lineto.com handles app/embedding questions. Embedding a font file in a distributed app is normally a separate "app / embedding" licence tier.
- Quote from a brand-guide site: "the real Ndot font is proprietary" (madegooddesigns.com).

**Verdict: do not bundle Ndot 55/57, NType 82, NType 82 Mono or Lettera Mono LL.** Using look-alikes
from the OFL fonts below is fine. (Caveat: I am not a lawyer. The statement "no redistribution
right found" is what I could verify, not a legal opinion; e-mail Nothing / Lineto if you ever want
the real fonts.)

---

## 2. Free (OFL) dot-matrix / pixel display fonts

All downloaded and measured. Glyph tests: digits 0-9, A-Z, a-z, punctuation `% : / - . , ( ) + & @ # ! ? ' " _ ·` and extras `° × ₹` checked with fontTools on the real files.
Licence for every font here is **SIL Open Font License 1.1** (read from the font's own name table id 13 and the repo OFL.txt). None of these files carries a Reserved Font Name that would hinder bundling unmodified.

| Font | Source / download | Axes / weights | Glyph coverage (verified) | Raw / deflate KiB | Look at large sizes | Look at small sizes | "87%", "09:30", "CSE1001" |
|---|---|---|---|---|---|---|---|
| **Doto** (Oliver Lalan, 2024) | Repo https://github.com/oliverlalan/Doto (fork googlefonts/Doto). Direct file: https://raw.githubusercontent.com/google/fonts/main/ofl/doto/Doto%5BROND,wght%5D.ttf . Specimen https://fonts.google.com/specimen/Doto | Variable, 2 axes: `ROND` 0-100 (square to round dots), `wght` 100-900 (dot SIZE, default 900). Monospace, 6x10 dot matrix, advance 0.6 em, cap height 0.7 em, ascent 950 / descent -250, no GSUB/GPOS (no kerning, no ligatures, no alternates) | Digits, A-Z, a-z, all tested punctuation, `° ×`; **missing `₹` and arrows**. 319 codepoints (Latin + Latin Ext) | 446 / 15.7 (variable, unsubset). Static ROND100 wght900 Latin subset: 98 / 5.6 | At wght 700-900 ROND 100 it is the closest free match to Nothing's Ndot: round dots, same 5x7-ish digit shapes. Beautiful from about 40 sp up | Wght 100-400 dots become hairline and vanish. At 20 sp and below with wght 800 it still decodes but looks noisy. Designed "for display purposes" per the repo | Digits and `%` excellent at 40 sp+. Caps `CSE1001` good. **Gotcha: the colon glyph is a 5-dot plus-shaped cluster that looks like a double dagger at small sizes**, so "09:30" reads a bit odd. Draw the colon yourself (two dots) for clocks |
| **Geist Pixel** (Vercel, 2026; 5 files Circle/Grid/Line/Square/Triangle) | https://github.com/vercel/geist-pixel-font (raw: `.../main/fonts/ttf/GeistPixel-Circle.ttf`). Blog: https://vercel.com/blog/introducing-geist-pixel . Licence: OFL.txt in repo ("This Font Software is licensed under the SIL Open Font License, Version 1.1") | Static, no axes, 5 separate files. Square/Grid/Line proportional (i=380 u, W=912 u). 480 glyphs, 7 stylistic sets, ligatures (`liga`, `dlig`, `ss01-06,09`) | Digits, A-Z, a-z, punctuation. `₹` missing, ASCII + Latin ext | Circle 312 / 39.5; Grid 191 / 37.8; Square 92 / 35.5 (Latin subsets: Circle 206 / 24.4, Grid 123, Square 56) | **Circle** = round dots on a regular grid, clearly "dot matrix", cleaner and more modern than Doto, more like Nothing's glyph-matrix aesthetic. Square = crisp pixel font | Circle is legible down to about 24 sp; Square/Line stay readable at 14-16 sp (it is a real text-capable pixel font) | Very good: tabular-looking digits, proper colon, `%` readable even at 24 sp |
| **Departure Mono** (Helena Zhang, v1.500) | https://github.com/rektdeckard/departure-mono ; https://github.com/rektdeckard/departure-mono/releases/download/v1.500/DepartureMono-1.500.zip (OTF + WOFF/WOFF2) | Static Regular only. 11 px grid (use sizes in multiples of 11 for crisp results). Features: `tnum`, `case`, `ss01/02`, `smcp`, etc. | 1079 codepoints. Digits, A-Z, a-z, punctuation, `° × ₹` all present (only arrows `→` etc. were in the test list and it has them) | 82.5 / 28.7 (Latin subset 19 / 7.0) | Pixel (square), not dotted. Terminal feel | Best small-size legibility of all pixel fonts here; works for labels at 12-14 sp | Excellent, slashed zero |
| **Silkscreen** (Jason Kottke) | https://github.com/googlefonts/silkscreen ; raw `.../ofl/silkscreen/Silkscreen-Regular.ttf` | Static Regular (+Bold). Caps-only design: lowercase maps to capitals | Digits, A-Z, a-z (as caps), 226 cps; missing `→ ₹` | 31.5 / 11.3 | Chunky 5 px bitmap, "retro game", not Nothing-like | Fine at tiny sizes (8-10 px grid) | OK but very wide, `%` is blocky |
| **Tiny5** (Stefan Schmidt) | `.../ofl/tiny5/Tiny5[BLED,JITT,ROND,wdth,wght].ttf` | Variable 5 axes (wght 100-900, wdth 50-200, ROND, BLED, JITT) | 1940 cps incl. `₹`-adjacent Latin; has all tested punctuation | 423 / 102 | Chunky bitmap; ROND/BLED can soften but result is "pixel", not "dot" | Readable | Fine but `%` ugly at some widths |
| **Pixelify Sans** | `.../ofl/pixelifysans/PixelifySans[wght].ttf` | Variable wght 400-700 | 574 cps | 77 / 29 | Friendly game-pixel look | Readable | Digits OK, character is playful, not technical |
| **Micro5** | `.../ofl/micro5/Micro5-Regular.ttf` | Static | 331 cps; no `→ ₹` | 52.7 / 17.1 | Very condensed 5-px, cramped | Tiny, tough | Digits too narrow |
| **DotGothic16** | `.../ofl/dotgothic16/DotGothic16-Regular.ttf` | Static; Japanese-focused | 8231 cps (CJK) | **2021 / 789 KB: far too big** | 16 px bitmap with square dots; not matrix-dot | Good at 16 px | OK but file size kills it |
| **Bitcount Grid Single** | `.../ofl/bitcountgridsingle/BitcountGridSingle[CRSV,ELSH,ELXP,slnt,wght].ttf` | Variable 5 axes | 396 cps | 221 / 42 | Square-dot grid look, quirky; heavy variation | Thin dots get noisy | OK, colon is oddly spaced |

Ranking for the Nothing look: 1. Doto (ROND 100, high wght) 2. Geist Pixel Circle 3. Geist Pixel Grid
4. Departure Mono (as a pixel-mono option) 5. the rest (not recommended).

Visual check: I rendered all of these with Pillow at 64 px and 30 px on black and inspected the images; the observations in the table come from that plus the glyph tests.

---

## 3. Free monospace / "Lettera Mono-like" fonts for labels

Lettera Mono LL is a warm typewriter-grotesque mono with narrow, slightly irregular letters. No
free font is identical. The closest feel for small caps labels with a technical tone: Geist Mono,
IBM Plex Mono, Space Mono, JetBrains Mono (a third-party design summary also names JetBrains Mono, IBM Plex Mono and Space Mono as clean substitutes).

| Font | Licence | Source URL | Weights / axes | Coverage (verified) | Raw / deflate KiB | Verdict |
|---|---|---|---|---|---|---|
| **Geist Mono** | OFL 1.1 | https://github.com/vercel/geist-font ; raw `https://raw.githubusercontent.com/google/fonts/main/ofl/geistmono/GeistMono%5Bwght%5D.ttf` | Variable wght 100-900 | 889 cps, all tested incl. `° × ₹` | 168 / 86.6 (static 400 Latin subset 36 / 18.5) | **Primary label font.** Neutral, crisp, great at 10-12 sp in caps with tracking. No ligatures to fight |
| **Space Mono** (Colophon, Google Fonts) | OFL 1.1 | https://fonts.google.com/specimen/Space+Mono ; raw `.../ofl/spacemono/SpaceMono-Regular.ttf`, `SpaceMono-Bold.ttf` | Static Regular, Bold (+ italics) | 624 cps, all tested incl. `₹` | 97 / 44.9 each (Latin subset 44 / 21.8) | **Fallback label font.** Quirky geometric, more "designery" than Lettera; static, works on all API levels. Note: Colophon also made Space Mono and Nothing's Ndot/NType, so the DNA is similar. (A `dlig` feature exists; leave off.) |
| **IBM Plex Mono** | OFL 1.1 (reserved name "Plex") | https://github.com/IBM/plex ; Google Fonts `ofl/ibmplexmono` | 8 weights, static | 930 cps, all tested | 132 / 55 (Regular only) | Closest to Lettera in warmth; heavier per file, do not subset-rename because of the reserved font name |
| **JetBrains Mono** | OFL 1.1 | https://github.com/JetBrains/JetBrainsMono | Variable wght 100-800 | 976 cps; no `₹` | 183 / 88 | Very legible, a bit tall; fine alternative |
| **DM Mono** (Colophon) | OFL 1.1 | `.../ofl/dmmono/DMMono-Regular.ttf` (Light/Regular/Medium) | Static, 3 weights | 381 cps; no `₹ →` | 48.6 / 25.7 | Smallest and prettiest, softer than Nothing |
| **Martian Mono** | OFL 1.1 | https://github.com/evilmartians/mono | Variable wght 100-800, wdth 75-112.5 | 511 cps; no `₹` | 145 / 75 | Wide, stylish; too wide for dense label rows |
| **Red Hat Mono** | OFL 1.1 | https://github.com/RedHatOfficial/RedHatFont | Variable wght 300-700 | 404 cps | 67 / 36 | OK but generic |
| **Sometype Mono** | OFL 1.1 | `.../ofl/sometypemono` | Variable wght 400-700 | 456 cps | 63 / ? | OK, a bit bland |
| Commit Mono | OFL 1.1 (commitmono.com) | not downloaded/verified | - | - | - | Not measured; skip, nothing it adds over Geist Mono |

### Pairing recommendation (one display, one mono, one body)

1. **Display: Doto** (ROND 100, wght 700-900) for large numerals and screen titles only.
2. **Mono label/data: Geist Mono** for ALL-CAPS section labels, chips, course codes (`CSE1001`), times, room numbers.
3. **Body: Geist** (sans) for course titles, faculty names, paragraphs, buttons. Same designer family as Geist Mono, so the metrics match; Latin + Latin Ext (no Devanagari/Tamil: Compose falls back to the system font per glyph for those). 169 / 84.5 KiB variable, static 400 subset 34 / 17.
   - Skip Inter (856 KiB variable, 447 KiB deflated); skip Space Grotesk unless you want a quirkier tone.
   - If you want zero extra bytes: use the system sans (Roboto) for body, Nothing OS itself ships Roboto/Inter by default.

Fallback combo (all static, works on API 24 without any variable-font code): **Geist Pixel Circle** or
Departure Mono + **Space Mono** + system Roboto.

---

## 4. Recommended phone type scale ("Nothing style")

Rules of thumb (also from Nothing's own guide: dot font for logo/product names only, mono small and never at display size, tracking small):
- Dot font only for hero numerals (attendance %, clock, marks, CGPA) and screen titles of 28 sp and above. Never for body text, buttons, list rows, form fields, error messages.
- Always `maxLines=1` (or autosize) for dot text so it never wraps mid-word.
- Never use Doto below 28 sp or below `wght` 500; between 28 and 47 sp use `wght` 700; at 48 sp and up use 800-900.
- Mono is for short metadata only (labels, codes, times, <= about 28 characters); anything a student must read for more than one line is body sans.

| Token | Font | Size / line-height | Weight (axis) | Letter-spacing | Case | Use |
|---|---|---|---|---|---|---|
| displayHero | Doto, ROND 100 | 96 / 96 sp | wght 900 | 0 | numerals/caps | One hero number per screen (87%, 09:30) |
| displayLarge | Doto | 64 / 68 | 900 | 0 | | Big stat cards |
| displayMedium | Doto | 44 / 48 | 800 | 0 | | Secondary numbers, widget clocks |
| headline | Doto | 32 / 36 | 700 | 0 | caps or Title Case, max about 18 chars | Screen title ("TIMETABLE"). Fallback to Geist 28/34 for long titles |
| titleLarge | Geist | 22 / 28 | Medium 500 | 0 | sentence | Card / section titles |
| titleMedium | Geist | 16 / 22 | Medium 500 | 0.1 sp | sentence | Course titles, list primary lines |
| bodyLarge | Geist | 16 / 24 | Regular 400 | 0 | sentence | Paragraphs |
| bodyMedium | Geist | 14 / 20 | Regular 400 | 0.1 sp | sentence | Faculty names, secondary lines |
| bodySmall | Geist | 12 / 16 | Regular 400 | 0.2 sp | sentence | Captions (minimum body size) |
| labelLarge | Geist Mono | 13 / 18 | Medium 500 | +1.3 sp (0.1 em) | UPPERCASE | Button text in outline buttons, tab labels |
| labelMedium | Geist Mono | 12 / 16 | Medium 500 | +1.2 sp | UPPERCASE | Section labels, chips ("ATTENDANCE") |
| labelSmall | Geist Mono | 11 / 14 | Regular 400 | +1.0 sp | UPPERCASE | Meta (never below 11 sp) |
| dataMono | Geist Mono | 14 / 20 | Regular 400 | 0 | as-is | Course codes (CSE1001), times (09:30-10:20), room numbers |

Accessibility:
- Dot fonts have low ink coverage, so perceived contrast is lower than the numeric ratio. Use pure white / near-white on black (or pure black on white). Do not put dot text in mid-grey; use grey only for Geist/Geist Mono labels, and keep those at >= 4.5:1 (e.g. `#A0A0A0` on `#000` is about 8:1, fine; `#666` on black is about 3.7:1, too low for 12 sp text).
- Always `sp` units. Android 14+ scales fonts nonlinearly up to 200%. Dot display text at 200% will overflow: either `Modifier` coerce `fontScale` to <= 1.3 for display tokens (wrap in `CompositionLocalProvider(LocalDensity provides Density(density, fontScale.coerceAtMost(1.3f)))`) or use `BasicText` with `autoSize` (foundation 1.8+).
- Provide `semantics { contentDescription = "Attendance 87 percent" }` when the dot text alone is ambiguous (dot `%` at small size can look like `X`). Screen readers read the underlying characters, so generally nothing is needed except for the `%` and `:` cases.
- Red accent (about `#D71920` / `#C8102E`) must not carry meaning alone and fails 4.5:1 on pure black for small text (about 4.0:1 for #D71920); use it for dots, underlines, status indicators and large text only.
- Honour "Remove animations"/reduced-motion if you animate dot sweeps.

---

## 5. Practical Compose notes

### Bundling

1. Place files in `app/src/main/res/font/`. File names must be lowercase `[a-z0-9_]` only, no brackets or hyphens. Rename `Doto[ROND,wght].ttf` to `doto_variable.ttf`, `GeistMono[wght].ttf` to `geist_mono_variable.ttf`, etc.
2. Keep the OFL text: add each font's `OFL.txt` (Doto: https://raw.githubusercontent.com/google/fonts/main/ofl/doto/OFL.txt , Geist: https://raw.githubusercontent.com/google/fonts/main/ofl/geistmono/OFL.txt) to an "Open source licences" screen or `docs/`/`assets/licenses/`. OFL requires the copyright + licence notice to travel with the font; it does not require attribution in the UI beyond that.
3. **minSdk caveat (your minSdk is 24):** Android docs: "Variable fonts are only supported on Android O (API 26) and above." On API 24-25 `variationSettings` is ignored and the file's default instance renders. Doto's default is `ROND=0, wght=900` (square dots), Geist Mono defaults to `wght` 400. Options:
   - (Recommended) bundle **static instances** so every API level looks identical. Create with fontTools: `fonttools varLib.instancer Doto[ROND,wght].ttf ROND=100 wght=900 -o doto_r100_w900.ttf`. Static Doto ROND100 wght900 = 170 KiB raw / 10 deflated (98 / 5.6 with `pyftsubset --unicodes=U+0020-007E,U+00A0-00FF,U+2013,U+2014,U+2018,U+2019,U+201C,U+201D,U+2022,U+2026`). OFL allows modification; Doto, Geist and Space Mono have no Reserved Font Name so subset/instance files keep their names legally. (IBM Plex has an RFN, so do not subset it.)
   - Or use variable files with an SDK guard that falls back to a static regular (as in the official Android doc).
4. Do not use `FontFamily(Font(...))` pointing at the brackets file name; AAPT rejects it.

### Code sketch (variable font, API 26+, with static fallback)

```kotlin
@OptIn(ExperimentalTextApi::class)
private fun dotFont(wght: Int): FontFamily =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        FontFamily(
            Font(
                resId = R.font.doto_variable,
                weight = FontWeight(wght),
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(wght),
                    FontVariation.Setting("ROND", 100f),   // custom axis
                ),
            )
        )
    } else {
        FontFamily(Font(R.font.doto_r100_w900_static)) // static instance, API 24-25
    }

val NothingDisplay = dotFont(900)   // 48 sp and up
val NothingHeadline = dotFont(700)  // 28-47 sp
val GeistMono = FontFamily(
    Font(R.font.geist_mono_regular, FontWeight.Normal),   // static instances are simplest
    Font(R.font.geist_mono_medium, FontWeight.Medium),
)
```

Each distinct `FontVariation.Settings` instantiates its own `Typeface` (cached by Compose); keep the
number of dot weights to 2-3. `FontVariation.Setting("ROND", 100f)` is the documented way to set custom
axes (Android docs, "Use custom axes").

### Rendering gotchas with dot fonts

- **Kerning / spacing:** Doto is monospaced (0.6 em advance) with no GPOS, so there is no kerning to
  worry about. Keep `letterSpacing = 0.sp` (or at most +0.02 em); negative tracking makes dots from adjacent glyphs collide, large positive tracking breaks the dot grid rhythm.
- **Line height:** Doto's natural line height is 1.2 em (ascent 950 + descent 250). Set `lineHeight` explicitly (as in the table) and use `LineHeightStyle(alignment = Center, trim = None)` for display text so big numerals stay centred in cards.
- **includeFontPadding:** In Compose BOM >= 2024.01.01 (1.6) it defaults to `false`, so you get no extra padding at your BOM `2026.09.00`; `LineHeightStyle.Trim` only works when it is false. Nothing to configure, but do not re-enable it.
- **Uppercase:** Prefer `text.uppercase()` (or `TextStyle` text transform in Compose 1.8+) over `fontVariantCaps`. Pass `Locale.ROOT` / `Locale.ENGLISH` to avoid Turkish dotless-i problems. Doto has real lowercase glyphs (legible but busy); Silkscreen has none. For labels use uppercase Geist Mono, for Doto titles use uppercase too (cleaner, closer to Nothing).
- **Synthetic bold:** If you only bundle one static file for a family, `FontWeight.Bold` triggers fake bold which smears dots. Set `fontSynthesis = FontSynthesis.None` in dot TextStyles.
- **Animation:** Animating `fontSize` of dot text re-lays out and re-rasterises every frame and the dot grid shimmers. Animate `graphicsLayer { scaleX/scaleY }` instead (slight blur is acceptable) or crossfade between two sizes.
- **Colon:** Draw it yourself for clocks (two 6-8 dp circles in a `Column`/Canvas) or render times in Geist Pixel Circle / Departure Mono, whose colon is a normal two-dot colon.
- **`₹` and non-Latin:** Doto, Geist Pixel and Silkscreen lack `₹`; Compose will fall back to the system font for that glyph (fine in a label row, wrong inside a hero number, so format with `Rs`/system font span).
- **Ligatures:** Geist Pixel has `liga`/`dlig`; Space Mono has `dlig`. Pass `fontFeatureSettings = "liga 0, dlig 0"` on technical strings if you see odd substitutions (course codes like `CS-1001`).
- **Text on e-ink-like very dark theme:** gamma makes thin dots disappear: stay at wght >= 700 on OLED black.

### APK size summary (deflated KiB, approximate APK cost)

| Asset | Raw KiB | Deflate KiB |
|---|---|---|
| Doto variable (full, 2 axes) | 446 | 15.7 |
| Doto variable, Latin subset | 259 | 9.0 |
| Doto static ROND100 wght900 (full / Latin subset) | 170 / 98 | 10.2 / 5.6 |
| Geist Pixel Circle (full / subset) | 312 / 206 | 39.5 / 24.4 |
| Departure Mono OTF (full / subset) | 82.5 / 19 | 28.7 / 7.0 |
| Geist Mono variable (full) | 168 | 86.6 |
| Geist Mono static 400 Latin subset | 36 | 18.5 |
| Geist variable (full) | 165 | 84.5 |
| Geist static 400 Latin subset | 34 | 17.0 |
| Space Mono Regular / Bold | 97 / 96 | 44.9 / 45.4 |
| DM Mono Regular | 48.6 | 25.7 |
| IBM Plex Mono Regular | 132 | 55.1 |
| JetBrains Mono variable | 183 | 88.4 |
| Inter variable (avoid) | 856 | 447 |
| DotGothic16 (avoid) | 2021 | 789 |

Dot fonts are made of many identical repeated outlines, hence the huge deflate ratio (Doto 446 KiB raw
becomes 16 KiB); they are cheap in the APK even though the raw file looks large. They do cost a little
RAM/time when parsed on first use (hundreds of contours); that is negligible for display tokens.

---

## Exact download URLs and licences

| Font | Licence | URL |
|---|---|---|
| Doto | SIL OFL 1.1 (Copyright 2024 The Doto Project Authors) | https://raw.githubusercontent.com/google/fonts/main/ofl/doto/Doto%5BROND,wght%5D.ttf (licence: `.../ofl/doto/OFL.txt`) |
| Geist Pixel (Circle, Grid, Line, Square, Triangle) | SIL OFL 1.1 (Copyright 2026 The Geist Pixel Project Authors) | https://raw.githubusercontent.com/vercel/geist-pixel-font/main/fonts/ttf/GeistPixel-Circle.ttf (and `-Grid`, `-Square`...) ; licence: `.../main/OFL.txt` |
| Departure Mono v1.500 | SIL OFL 1.1 (Copyright 2022-2024 Helena Zhang) | https://github.com/rektdeckard/departure-mono/releases/download/v1.500/DepartureMono-1.500.zip |
| Geist Mono | SIL OFL 1.1 (Copyright 2024 The Geist Project Authors) | https://raw.githubusercontent.com/google/fonts/main/ofl/geistmono/GeistMono%5Bwght%5D.ttf |
| Geist (sans) | SIL OFL 1.1 | https://raw.githubusercontent.com/google/fonts/main/ofl/geist/Geist%5Bwght%5D.ttf |
| Space Mono | SIL OFL 1.1 | https://raw.githubusercontent.com/google/fonts/main/ofl/spacemono/SpaceMono-Regular.ttf and `SpaceMono-Bold.ttf` |
| IBM Plex Mono | SIL OFL 1.1 | https://raw.githubusercontent.com/google/fonts/main/ofl/ibmplexmono/IBMPlexMono-Regular.ttf |
| JetBrains Mono | SIL OFL 1.1 | https://raw.githubusercontent.com/google/fonts/main/ofl/jetbrainsmono/JetBrainsMono%5Bwght%5D.ttf |
| DM Mono | SIL OFL 1.1 | https://raw.githubusercontent.com/google/fonts/main/ofl/dmmono/DMMono-Regular.ttf |
| Silkscreen | SIL OFL 1.1 | https://raw.githubusercontent.com/google/fonts/main/ofl/silkscreen/Silkscreen-Regular.ttf |
| Ndot 55/57, NType 82, Lettera Mono LL | Proprietary / commercial. **Do not bundle** | n/a |

## Sources

- https://github.com/oliverlalan/Doto , https://fontsource.org/fonts/doto/about , https://github.com/google/fonts/tree/main/ofl/doto
- https://github.com/vercel/geist-pixel-font , https://vercel.com/blog/introducing-geist-pixel
- https://github.com/rektdeckard/departure-mono
- https://nothing.wiki/nothing/brand_reference (unofficial)
- https://fontsinuse.com/uses/59510/nothing-phone , https://www.fontsinuse.com/typefaces/233367/ndot
- https://github.com/xeji01/nothingfont , https://nothing.community/d/104-ndot57-the-nothing-typeface
- https://lineto.com/information/legal/legal-information/eula , https://www.fontsinuse.com/typefaces/32553/ll-lettera-mono
- https://developer.android.com/develop/ui/compose/text/fonts (variable fonts, `FontVariation`, API 26+)
- https://medium.com/androiddevelopers/fixing-font-padding-in-compose-text-768cd232425b , https://developer.android.com/develop/ui/compose/text/style-paragraph (includeFontPadding / LineHeightStyle)

## Caveats

- Rendering judgements come from Pillow renders on a desktop, not from a phone; confirm on the real
  device (the project's rule: real phone over USB only) before locking the sizes.
- I could not verify (a) any new Nothing typeface in OS 3.x/Phone (3), (b) any official Nothing licence text, (c) Commit Mono's current licence/files.
- The colour contrast numbers are approximate calculations, not tool-measured.
