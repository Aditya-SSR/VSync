# V-Sync "Dot" UI style: Nothing-inspired design-language research and spec

Status: research and proposal only. No app code was changed.
Scope of the first pass: (a) bottom navigation bar, (b) Academics page, (c) Settings / Account page.
Date of research: 2026-12-09.

> Naming and trademark: this is an "inspired by" style. Do not ship the words "Nothing", "Nothing OS", "Glyph",
> the Nothing logo or wordmark, the N-dot wordmark lettering, or the proprietary Ndot / NType 82 fonts.
> Suggested user-facing style name: **Dot** (or "Mono"). Details in section 9.

---

## 0. How to read this document (confidence levels)

Nothing publishes no public UI design guideline for Nothing OS. Everything below is therefore one of:

| Tag | Meaning |
|---|---|
| **[SRC]** | Stated or measured in a cited source (press, Nothing's own pages, or a token extraction of nothing.tech). |
| **[OBS]** | Observed or approximate: community or third-party reconstruction (for example the red hex). Treat as approximate. |
| **[PROP]** | My proposal, extrapolated from the language so it works in a Compose student app. Not something Nothing documents. |

Where I could not verify a detail from a fetchable source (several Nothing pages and community threads returned 403, 404 or "failed to load"), it is tagged [PROP] on purpose rather than presented as fact. See "Gaps" in section 10.

---

## 1. What the Nothing design language actually is (summary)

1. **Monochrome first.** Black, white, greys. Icons were made monochrome in Nothing OS 2.0 so the home screen drops "colour cues" [SRC: 9to5google monochrome icon pack; Android Authority/Android Central coverage]. White icons in light mode, black icons in dark mode, and the theming is forced onto apps that do not support it [SRC].
2. **Red is the single accent**, used sparingly (brand red approx `#D71921`) [OBS]. Reviewers summarise the OS as "dot-based design, black, white and red" [SRC: press summary found in search results].
3. **Dot matrix is the signature motif**: dot-matrix clocks, widgets, folder art, fingerprint and charging animations, boot-logo, and in hardware the Glyph Matrix (25x25 LEDs on Phone (3)) [SRC]. Nothing OS 3.0 made the dot matrix "more dynamic" and added an interactive dot-animation engine for UI, apps and widgets [SRC: Beebom, 9to5google].
4. **Typography is a three-voice system**: a dot-matrix display face (Ndot) for identity moments, a clean grotesk for reading (NType 82 on the web; Inter then Geist in the OS), and an all-caps monospace (Lettera Mono) for labels, buttons and nav links [SRC: fontsinuse, shadcn.io token extraction].
5. **The OS moved away from Ndot for utility text.** Nothing OS 3.0 removed the dot font from Settings headers and the lock-screen clock in favour of a readable sans [SRC: 9to5google, Beebom, PhoneArena summary]. Nothing OS 5.0 (Android 17 based, open beta) switches the system typeface from Inter to **Geist** and refines Settings, Camera, Gallery and status bar for consistency [SRC: nothing.tech OS 5.0 page, Beebom]. **Lesson: authentic modern Nothing = readable sans for content, dots as accent, not dots everywhere.**
6. **True black.** Nothing OS 4.0 added "Extra Dark" with true-black backgrounds instead of Android's dark grey [SRC: 9to5google, GSMArena]. This matches V-Sync's existing "dark is always pure black" rule.
7. **Functional, not ornamental.** Carl Pei: "We don't do ornaments." Head of Design Adam Bates on the Glyph Matrix: "less distraction, more meaning", ambient, glanceable communication [SRC: Forbes/Yahoo summary, Design Milk].
8. **Honest and technical aesthetic**: transparent hardware, exposed internals; typography draws on 1980s IBM mainframe raw digital fonts and colours [SRC: fontsinuse]. Think instrument panel, spec sheet, label printer.
9. **Direction of travel (2025-26):** OS 4.0 "refined design", wider QS tiles, cleaner icons; OS 5.0 "Lucent" translucency, wallpaper-aware colour, tinted icons, Micrographics clock (restrained, hardware-inspired) [SRC]. So the classic pure-mono look is the "iconic" Nothing; newer builds loosen it. For V-Sync, the pure-mono look is the right target because it is the recognisable one.

---

## 2. Colour

### 2.1 Known / observed brand values

| Name | Hex | Confidence | Note |
|---|---|---|---|
| Black | `#000000` | [SRC] | Text, primary button fill, footer on nothing.tech (`--color-dark`). |
| White | `#FFFFFF` | [SRC] | Page background, secondary button fill (`--color-light`). |
| Ink muted (light theme secondary text) | `#585A5A` | [SRC] shadcn.io extraction of nothing.tech | |
| Hairline (borders/dividers, light) | `#E5E7EB` | [SRC] same | 1px on cards, inputs, dialogs, tags. |
| Nothing Red | `#D71921` | [OBS] madegooddesigns.com; explicitly "approximate, no official hex published" | Widely used by community/design write-ups. |
| Deep red | `#B01319` | [OBS] same | Pressed/dark variant. |
| Cool grey | `#8A8A8E` | [OBS] same | Secondary text on dark. |

The nothing.tech web UI defines **no accent colour at all** (red is not used for UI chrome there); colour on the site comes from photography [SRC: shadcn.io]. In the OS, red appears in tiny brand moments (dot widgets, indicators, key hardware accents). So "red = rare" is the safe reading.

### 2.2 Proposed V-Sync "Dot" palette [PROP, anchored on the above]

Dark (default, true black, matches existing pure-black rule):

| Token | Hex | Use |
|---|---|---|
| `bg` | `#000000` | Page. |
| `surface` | `#0F0F10` | Cards, list groups. |
| `surfaceHigh` | `#1A1A1C` | Pressed card, nav pill fill, chip fill, inactive switch track. |
| `outline` | `#2C2C2E` | 1dp hairlines, dotted dividers, unlit ring dots. |
| `outlineStrong` | `#48484A` | Outlined button border, focused input. |
| `textPrimary` | `#FFFFFF` | Titles, numerals. |
| `textSecondary` | `#8A8A8E` | Sub-labels, mono caps labels. |
| `textTertiary` | `#5A5A5E` | Disabled, hints, unlit dot text. |
| `accent` (red) | `#D71921` | See 2.3. |
| `accentPressed` | `#B01319` | Pressed red. |
| `onAccent` | `#FFFFFF` | |

Light:

| Token | Hex | Use |
|---|---|---|
| `bg` | `#F2F2F2` | Page (soft off-white so white cards read). |
| `surface` | `#FFFFFF` | Cards. |
| `surfaceHigh` | `#E8E8E8` | Pressed, chips, inactive track. |
| `outline` | `#E5E7EB` | Hairlines (matches nothing.tech). |
| `outlineStrong` | `#C9CBCF` | Borders on outlined buttons. |
| `textPrimary` | `#000000` | |
| `textSecondary` | `#585A5A` | Matches nothing.tech muted ink. |
| `textTertiary` | `#9A9C9C` | |
| `accent` | `#D71921` | Same red; no tint change. |

### 2.3 Red usage rules [PROP, from "red as single rare accent"]

Allowed (at most one red element per screen region, and not in every region):
- The "needs attention" signal: attendance below 75 % (ring segment, numeral, or dot).
- Unread / pending dot on a nav icon.
- The destructive action text ("Log out").
- Active recording / running state dot (for example "Syncing" pulse).
- Optional: a single 6 dp red dot as a signature on the page header (like a brand full stop), only if a user toggle exists.

Never: red backgrounds for big cards, red buttons for primary actions, red icons in lists, red + green traffic-light pairs. **Replace the existing success/edge/danger tonal triple** with: white = safe, mid grey = edge, red = danger. Safe is the default state and gets no colour.

### 2.4 Icon rules
- Monochrome only. Same colour as text (`textPrimary` or `textSecondary`), never tinted per feature [SRC: monochrome icon pack behaviour].
- Outlined, uniform stroke (about 1.5 dp at 24 dp), rounded caps, no filled/duotone variants; selected state is shown by colour/indicator, not by swapping to a filled glyph [PROP; consistent with monochrome language].
- Existing app uses Lucide icons for tiles (`Lucide.ClipboardCheck` etc.). Lucide's thin outline style is already a good fit for Dot; keep Lucide for this style and avoid the Pixel Material Rounded set.

---

## 3. Typography

### 3.1 Observed system

| Role | Nothing face | Where | Source |
|---|---|---|---|
| Display / dot | **Ndot** (Ndot 55/57), proprietary, from Seventy Agency + Colophon Foundry | Product names, boot logo, lock-screen clock (older OS), Settings sub-headers (OS 1-2), dot widgets | fontsinuse; nothing.community Ndot thread (title only readable) |
| Reading text | **NType 82** (web); Inter (OS 3-4); **Geist** (OS 5.0) | Body, headings | fontsinuse; nothing.tech OS 5.0 page; Beebom |
| Labels | **LL Lettera Mono**, uppercase | Buttons, nav links, captions, tags | shadcn.io extraction; fontsinuse |

nothing.tech token extraction [SRC]:

| Token | Family | Size / line | Notes |
|---|---|---|---|
| display-lg | Ndot | 40 / 40 | Only product names. |
| display-md | Ndot | 20 / 20 | |
| heading-lg | NType 82 | 32 / 35 | |
| heading-md | NType 82 | 24 / 30 | |
| body-lg | NType 82 | 24 / 32 | |
| body-md | NType 82 | 16 / 22 | |
| label-md | Lettera Mono | 14 / 20 | Uppercase. |
| label-sm / button / nav-link | Lettera Mono | 11 / 12 | Uppercase. |
| caption | Lettera Mono | 12 / 16, letter-spacing -0.48 px | |

Rule from that extraction: Ndot used **only** for product identity (all caps 20-40), mono caps for all labels, NType for reading; never mix mono in mixed case.

### 3.2 Licensing and free substitutes [PROP, verify licences before shipping]

Ndot, NType 82 and Lettera Mono are proprietary or third-party commercial; Ndot was not officially downloadable. Use free look-alikes:

| Role | Substitute | Licence (verify) |
|---|---|---|
| Dot display | **Doto** (Google Fonts, variable, rounded-dot matrix) | OFL |
| Dot display, pixel alt | Silkscreen (named by shadcn.io/madegooddesigns as stand-in) | OFL |
| Body | **Geist** (the same family Nothing OS 5.0 adopted) | OFL |
| Mono labels | **Geist Mono**, or JetBrains Mono / Space Mono | OFL |

Alternative that needs no font: draw numerals as a dot grid on Canvas (section 6.3), which is more distinctive than any font and avoids all licensing questions.

### 3.3 Proposed V-Sync type roles [PROP]

| Role | Font | Size / line | Weight | Case / spacing | Use |
|---|---|---|---|---|---|
| `dotHero` | Doto or Canvas dots | 64-96 sp | 400 | normal | Overall attendance %, GPA, countdown. One per screen. |
| `dotTitle` | Doto | 32 / 36 sp | 400 | normal | Page title ("Academics", "Settings"). Max one. |
| `title` | Geist | 20 / 26 sp | 500 | sentence | Card titles, sheet titles. |
| `body` | Geist | 16 / 22 sp | 400 | sentence | Row titles, paragraphs. |
| `bodySmall` | Geist | 14 / 20 sp | 400 | sentence | Row sub-text, in `textSecondary`. |
| `labelMono` | Geist Mono | 11 / 12 sp | 400-500 | UPPERCASE, +0.08 em | Section headers, chips, nav labels, buttons, "SYNCED 2H AGO". |
| `labelMonoLg` | Geist Mono | 13 / 18 sp | 400 | UPPERCASE | Card tiny headings ("ATTENDANCE"). |
| `numMono` | Geist Mono | 12-14 sp | 400 | tabular | `38/45`, `82.2%`, dates. |

Respect the app's text-size slider (0.9 to 1.5): scale body/mono; keep `dotHero` fixed with a cap so it does not overflow.

---

## 4. Shape, layout, density

### 4.1 Radii, spacing, strokes

Observed on the website (SRC, shadcn.io): buttons and inputs 6 px, cards/dialogs 8 px, 1 px hairline borders, no shadows, 8 px base unit, nav height 64 px. The OS uses much rounder forms: circular resizable Quick Settings tiles (OS 3.0, replacing "giant pills"), segmented Settings groups, a thick brightness slider [SRC: Beebom]. So Dot = **large-radius containers + hairline borders + zero shadow**.

| Token | Value | Notes |
|---|---|---|
| Base grid | 4 dp, layout in multiples of 8 | web uses 8 [SRC]. |
| `space.page` | 20 dp horizontal | |
| `space.card` | 18-20 dp inner padding | |
| `space.gap` | 8 dp between grid tiles; 3 dp between rows in a group | tight, like segmented lists. |
| `space.section` | 28 dp between sections | |
| `radius.card` | 28 dp | big tiles/cards (matches existing `CardShape` 28 dp, so the same layout code works). |
| `radius.group.outer` / `.inner` | 28 dp / 6 dp | segmented lists: only the first/last row get the big radius. |
| `radius.tile` | 24 dp | Academics tiles. |
| `radius.pill` | 999 dp | buttons, chips, nav, switch, segmented control. |
| `radius.input` | 16 dp | text fields. |
| `stroke.hairline` | 1 dp | card borders in light theme and on elevated surfaces. |
| `stroke.icon` | 1.5 dp | |
| `stroke.ring` | 3 dp track / dots 3 dp diameter | progress ring. |
| `elevation` | 0 | no shadows; depth from tone + hairline. |
| Touch target | 48 dp min | |

Cards: filled (`surface`) **plus** 1 dp `outline` hairline in dark; in light, white card on `#F2F2F2` with hairline. Never gradients, never glass blur.

### 4.2 Dividers
Dotted dividers are on-brand: a 1 dp line of round 1.5 dp dots every 6 dp (Compose: `Stroke(width = 2.dp, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, 12f)))`). Use between groups of rows **inside** a card or as the header rule under a section label. Solid hairline is acceptable between segmented rows; do not use both.

### 4.3 Grid texture
A very faint dot-grid background (1.5 dp dots on a 24 dp pitch at 6 % white) is allowed only behind hero cards (the attendance hero), never on the whole page, so text stays calm. [PROP]

---

## 5. Component specs

All sizes in dp unless stated. "Mono caps" = `labelMono`.

### 5.1 Bottom navigation bar (detailed proposals in section 7a)
- Container: floating pill, `surface` fill, 1 dp `outline` border, no shadow. Height 64. Width = screen - 40, max 340. Bottom margin = navigation-bar inset + 12.
- 4 slots (For You, Timetable, Academics, Account). Icon 24, 1.5 dp stroke, `textSecondary`; selected `textPrimary`.
- Selected indicator: small solid white dot, 5 dp, 6 dp under the icon (dot-matrix cue). Not a tonal capsule behind the icon. Unselected = no dot.
- Optional label: mono caps 9-10 sp under selected icon only, or hidden (existing bar is icons only; a11y label stays).
- Press: icon scales 0.92, dot jumps with a spring; haptic tick on change (existing `rememberTicks()`).
- Keep the existing scroll-hide behaviour (`NavBarScrollState`), but slide it fully off-screen like now.
- Badge: 6 dp red dot, top-right of icon (e.g. attendance risk on Academics).

### 5.2 Top app bar / page header
- No coloured toolbar. Left-aligned.
- Row 1: mono caps overline (page context or live meta: `SYNCED 2H AGO`), `textSecondary`.
- Row 2: `dotTitle` page title (Doto 32). Only on the three root tabs; sub-pages use `title` 20 Geist.
- Back button: 40 dp circle, 1 dp `outline` border, no fill, thin arrow (not a tonal circle).
- Actions: 40 dp outlined circles, same style. Scroll behaviour: title collapses; large hero numeral stays.

### 5.3 Cards
- `surface`, radius 28, 1 dp outline, padding 20. Header = mono caps label at top-left (`ATTENDANCE`), optional index or arrow `↗` top-right in `textSecondary`. Body = one number or one sentence. At most one red element.
- Pressed: fill to `surfaceHigh`, scale 0.98 (no ripple blob).
- "Inverted" hero variant: white fill / black text in dark mode (and the reverse in light). Max one per screen. This is the Nothing "white pill on black" look.

### 5.4 List rows (settings)
- Group container: `surface`, radius 28 outer / 6 inner, 3 dp gap between rows (segmented, like OS Settings per Beebom).
- Row: min height 60; leading icon 22 (bare, no bubble, no colour, `textPrimary`); title `body`; sub-line `bodySmall`/`textSecondary`; trailing = switch, mono value (`ON`, `SEM 3`), or a thin chevron `›` 16 dp `textTertiary`.
- Section header above group: mono caps, `textSecondary`, 12 dp left padding, followed by nothing (no rule) or a dotted rule.
- Destructive row: title in red; no icon fill.

### 5.5 Switch
- 52 x 30 pill. [PROP]
- Off: transparent track, 1.5 dp `outlineStrong` border, 14 dp `textSecondary` thumb.
- On: **white** track (`textPrimary`), black thumb 22 dp (full inversion). No red, no green.
- Motion: thumb slides with spring (damping 0.8, stiffness 500); haptic tick; 120 ms colour crossfade. Matches the "dot = on" metaphor: optionally a small dot in the thumb centre.

### 5.6 Segmented control (for theme mode and Theory/Lab, Pixel/Dot style)
- Pill container 44 dp tall, `surface` fill + 1 dp outline. Selected segment = white pill with black mono caps text; unselected = transparent with `textSecondary` mono caps. 2 to 4 segments. Slide the selection pill with a spring; haptic tick.

### 5.7 Chips
- Pill, height 32, 1 dp `outline` border, transparent fill, mono caps 11 sp, padding 14 dp. Selected = white fill, black text. Status chip (`LOW`) = red outline + red text, no fill.
- Semester chip on profile card: pill outline with `CalendarDays` icon + mono caps `WIN SEM 24-25 ▾`.

### 5.8 Buttons
- Primary: pill, 48 dp tall, **white fill / black mono-caps label** (dark theme), black/white in light. Not red.
- Secondary: pill, 48 dp, transparent, 1 dp `outlineStrong` border, white mono-caps label.
- Text button: mono caps, underline-free, `textPrimary`.
- Destructive: outlined, red label (`LOG OUT`); red filled only in confirmation dialog's final action.
- Press: invert (primary becomes `surfaceHigh`/white text) rather than ripple; haptic tick.
- Note the website uses 6 px radii (`button-md`, 11 px mono caps, height 40) [SRC]; pill is the OS-friendly adaptation. Pick one and use it consistently.

### 5.9 Progress ring (dotted)
See 6.1. Sizes: hero 148 dp, tile 56 dp, inline 28 dp.

### 5.10 Sliders (text size)
- Thick (8 dp) pill track, `surfaceHigh` empty, white filled, no visible thumb (the fill end is the thumb) or a 20 dp white circle; value readout in mono caps. Brightness slider in OS is thick and bottom-anchored [SRC: Beebom]. Tick marks as dots every 10 %.

### 5.11 Dialogs and bottom sheets
- Dialog: `surface`, radius 28, 1 dp outline, no scrim blur (just 60 % black scrim), title `title`, body `bodySmall`, actions right-aligned: text button + primary pill.
- Bottom sheet: radius 28 top corners, a 4 x 28 dp grabber drawn as 3 dots (• • •) instead of a bar, title row with mono caps label. Same `bg`/`surface` as page (existing sheet already uses `background`).

### 5.12 Text fields
- Outlined 16 dp radius, 1 dp `outline`, label as mono caps above the field (not floating), cursor white. Error state: red text line below, no red border fill.

### 5.13 Loading and empty
- Loading: a 5x5 dot matrix where dots pulse in a sweeping pattern (not a spinner, not the Pixel LoadingIndicator). Empty state: a static dot-matrix glyph (calendar, inbox) + one mono-caps line. [PROP; ties to interactive dot animation engine, SRC]

---

## 6. Data visualisation language

### 6.1 Dotted ring (attendance, progress)
- N = 60 dots placed on a circle (6 deg step). Lit dots = round(pct/100 x N) from 12 o'clock clockwise.
- Lit = `textPrimary`; unlit = `outline`; dot diameter ~ 0.045 x ring diameter; track is the dots themselves (no solid stroke).
- Centre: `dotHero` numeral and a mono-caps caption.
- Danger (pct < 75): lit dots **above the 75 % mark stay white; the whole lit arc turns red**, or only the last lit dot is red (subtle variant). Mark the 75 % threshold with one longer tick/larger dot.
- Animation: dots light in sequence over ~700 ms (30 ms stagger bound), once on first show, with a tick haptic per 10 dots optional.

### 6.2 Segmented / dot-bar progress (per-course attendance, marks)
- Row of 20 pill segments (width ~ (w-19*3)/20, height 8, radius 4, 3 dp gap), lit count = pct/5. 75 % tick = a small notch (segment 15). Lit white; below-threshold courses red.
- Marks stacked score bar: same segments, filled count = got/total x 20; label `38 / 50` mono.

### 6.3 Big dot numerals
Preferred: Canvas 5x7 (or 3x5 for small) dot font for digits 0-9, `%`, `.`; dot = filled circle radius 0.34 x pitch; unlit dots drawn at 12 % alpha so the grid is visible (reads as the lock-screen dot clock / Glyph Matrix [SRC]). Alternative: Doto font. Count-up animation allowed (existing rule), but snap digits in steps rather than smooth tween, like a matrix refreshing.

### 6.4 Backgrounds
Dot grid texture behind hero only (4.3). Charts: monochrome only; series differentiated by dash/dot patterns and opacity, never hue.

---

## 7. Layout proposals for V-Sync

Real content comes from the existing code: tabs are For You, Timetable, Academics, Account (`MainActivity.kt` lines 162-165, icon-only `FloatingTabBar` in `TabBar.kt`); the Academics hub in `AcademicPages.kt` (`AcademicsTab`) lists Attendance and Marks as featured wide cards with a live hint (lowest attendance %, course count), then Exam Schedule, Course Page, Calendar, Grades, Biometric Log, DA Upload, Outing, Faculty Info, Open VTOP, More (Skip Planner, GPA Planner, Payments, Capstone), several of them hideable via prefs; Account lists Profiles, Manage credentials, Refresh all data, Automatic OTP Fetching, Appearance, Customization, Thumb Dock, Technical, Website, Privacy Policy, About, Logout.

Note on authenticity: Nothing's own first-party apps (Settings, Clock, Weather) mostly use standard Android navigation; I found no source that documents a Nothing-specific bottom bar [GAP]. The bar below is therefore an extrapolation of the language (monochrome, dot indicator, mono caps, pill), not a copy of something Nothing ships.

### 7a. Bottom navigation bar

**Option A (recommended): "dot indicator pill".** Icons only (as now), outlined, a lit dot under the selected icon.

```
 (screen content)

        ┌──────────────────────────────────────┐   64 dp tall, radius 32
        │                                      │   fill surface #0F0F10
        │    ⌂        ▦        ◎        ◔      │   1 dp outline #2C2C2E
        │    ●                                 │   icons 24dp, 1.5dp stroke
        └──────────────────────────────────────┘
          selected = white icon + 5 dp white dot, others = grey #8A8A8E
```
- Dot hops between slots with a spring; icon of the selected tab brightens, no capsule behind it.
- Academics shows a 6 dp red dot on the icon when any course is below 75 %.
- Drag-to-scrub across the bar stays (existing gesture); each change = tick haptic.

**Option B: "mono caps tabs".** Labels only on the selected tab, inverted pill.
```
        ┌──────────────────────────────────────┐
        │  ⌂     ▦     ┏━━━━━━━━━━━━━┓   ◔     │
        │              ┃ ◎ ACADEMICS ┃         │   selected: white pill, black text,
        │              ┗━━━━━━━━━━━━━┛         │   mono caps 11sp; others icon-only
        └──────────────────────────────────────┘
```
Option B is more "Nothing website" (mono caps nav), A is more "dot-matrix OS". Offer both in Appearance only if cheap; ship A first.

**Option C: flush bar.** Full-width, `bg` black, 1 dp top hairline, four mono-caps labels (`HOME  TIMETABLE  ACADEMICS  ACCOUNT`) with a dot above the active one. Most utilitarian; pairs best with the dotted dividers. Keep as a fallback if the floating bar clashes with the Thumb Dock.

Icon mapping (Lucide, outlined): For You = `House`, Timetable = `CalendarDays`, Academics = `GraduationCap`, Account = `User`.

### 7b. Academics page

Goals: live stats first, then a calm grid. One hero (inverted or dotted) and nothing red unless attendance is below 75.

```
┌────────────────────────────────────────┐
│ ACADEMICS                SYNCED 2H AGO │  mono caps overline + meta
│ Academics                              │  dotTitle (Doto 32)
├────────────────────────────────────────┤
│ ATTENDANCE                          ↗  │  hero card, radius 28, dot-grid bg
│                                        │
│   ·:·:·:·:·:·                          │
│  ·          ·    82%                   │  dotted ring 148 dp, dot numerals
│  ·          ·    OVERALL               │  (white lit; red if any course < 75)
│   ·:·:·:·:·:·                          │
│ ────────────────────────────────────── │  dotted divider
│ 5 SAFE   1 EDGE   0 BELOW 75           │  mono caps stats, red only if >0
│ LOWEST  CSE2003  71%                   │
├───────────────────┬────────────────────┤
│ MARKS         01  │ EXAMS          02  │  2-col grid, tiles radius 24,
│ ▢ icon            │ ▢ icon             │  min height 128, icon top-left 24dp,
│ 6 courses         │ NEXT: 14 DEC       │  stat bottom in mono, title in Geist
├───────────────────┼────────────────────┤
│ CALENDAR      03  │ GRADES         04  │
│ DECEMBER          │ GPA 8.7            │
├───────────────────┼────────────────────┤
│ COURSE PAGE   05  │ BIOMETRIC      06  │
├───────────────────┼────────────────────┤
│ DA UPLOAD     07  │ OUTING         08  │
├───────────────────┼────────────────────┤
│ FACULTY       09  │ OPEN VTOP      10  │
├───────────────────┴────────────────────┤
│ MORE  ·  Skip planner · GPA planner ·  │  full-width row card, mono caps,
│          Payments · Capstone         › │  opens existing MorePage
└────────────────────────────────────────┘
```

Rules:
- Hero is the existing "Attendance" tile promoted to a stat card: overall % = sum(attended)/sum(total) via the existing attendance standing logic; counts safe/edge/below from the same data (existing code computes `lowest` and per-course standing). If no data: ring shows all-unlit dots and `--`.
- Marks and Exams get live one-liners (course count; next exam date) in mono caps at the bottom of the tile; other tiles show only title + icon.
- Index numbers (`01`...) are mono caps `textTertiary`, top-right: a spec-sheet/Nothing-product-grid cue. Optional; drop if it feels noisy.
- Respect the existing hide flags (`hideAcademicCalendar`, `hideGrades`, `hideBiometric`, `hideDigitalAssignments`, `hideOuting`, `hideFacultyInfo`, `hideOpenVtop`): indexes renumber.
- List-view toggle (existing): rows with leading icon, mono caps title, trailing stat, dotted dividers; same data.
- Tiles: `surface` + 1 dp outline, radius 24, no colour; icon in `textPrimary`. Press = fill to `surfaceHigh`, tick haptic.
- Stagger-in animation retained but as an opacity step (no slide) to feel "matrix refresh".

### 7c. Settings / Account page

```
┌────────────────────────────────────────┐
│ SATURDAY, 9 DECEMBER                   │  mono caps date
│ Good evening                           │  dotTitle (Doto 32)   (greeting stays here only)
├────────────────────────────────────────┤
│  ╭──────╮                              │  profile card, radius 28, 1 dp outline
│  │ ·:·: │  Jane Doe                    │  avatar: 76 dp circle, dotted ring border,
│  │ J D  │  21BCE0000                   │  initials in dot font; VTOP photo if present
│  ╰──────╯                              │  name Geist 20; reg no mono
│  ( ◔ WIN SEM 24-25  ✎ )                │  semester chip (outlined pill), opens sheet
├────────────────────────────────────────┤
│ ACCOUNT                                │  mono caps section label
│ ┌──────────────────────────────────┐  │
│ │ ◎  Profiles          2 ACCOUNTS ›│  │  segmented group:
│ │ ⚿  Manage credentials          › │  │  28 dp outer / 6 dp inner radius,
│ │ ⟳  Refresh all data   SYNCING…   │  │  3 dp gaps, bare icons
│ │ ✉  Automatic OTP fetching   ON ›│  │
│ └──────────────────────────────────┘  │
│ APPEARANCE                             │
│ ┌──────────────────────────────────┐  │
│ │ ◐  Appearance  DARK · DOT STYLE ›│  │  <- UI style (Pixel / Dot) lives here
│ │ ▦  Customization               › │  │
│ │ ☝  Thumb dock                 ON │  │
│ └──────────────────────────────────┘  │
│ ADVANCED                               │
│ ┌──────────────────────────────────┐  │
│ │ ⚙  Technical    LOW-DATA OFF   › │  │
│ └──────────────────────────────────┘  │
│ ABOUT                                  │
│ ┌──────────────────────────────────┐  │
│ │ ⌁  Website                     ↗ │  │
│ │ ⛨  Privacy policy              ↗ │  │
│ │ ⓘ  About                       › │  │
│ └──────────────────────────────────┘  │
│ ┌──────────────────────────────────┐  │
│ │ ⇥  Log out                (red)  │  │  only red text on the page
│ └──────────────────────────────────┘  │
└────────────────────────────────────────┘
```

Rules:
- The big-title-at-top is the closest documented Nothing Settings cue (older OS used Ndot sub-headers on second-level Settings items [SRC: GSMArena Phone (1) long-term review], though OS 3.0+ dropped them for sans [SRC]). Use the dot font only for the page title, not for rows.
- The existing cookie/blob avatar, breathing blobs and tonal icon bubbles are Pixel-specific and are replaced by: outlined circle + dotted ring avatar, bare icons.
- Add an **Appearance > Style** segmented control `PIXEL | DOT` (this is the entry point of the second UI style) plus the existing dark/light/system and text-size slider; "Pure black" is implied in Dot (always `#000000` in dark).
- Appearance sub-page in Dot: Mode segmented (`DARK | LIGHT | SYSTEM`), Style segmented, text-size slider with dot ticks, **Accent dot** toggle (shows/hides the optional red full-stop), app-icon picker as a 2x2 grid of outlined cards with the selected one inverted (white fill).
- Palette picker (nine colours) is Pixel-only; hide it in Dot or reduce it to one choice: red accent on/off.
- Row trailing values in mono caps: `ON`, `OFF`, `2 ACCOUNTS`, `SYNCING…`.
- Log out confirmation: dialog from 5.11 with a red-label final action.

---

## 8. Motion, sound and haptics

| Topic | What Nothing does | Spec for Dot |
|---|---|---|
| Dot animation | OS 3.0 added a new interactive dot-animation engine for UI, apps and widgets; fingerprint-unlock and charging animations use dot matrix [SRC: Beebom, Nothing community, Notebookcheck (leak: three layers, input / live interaction / output)] | Dot ring fill, 5x5 dot loader, dots that react to touch (a radial ripple that brightens neighbouring dots in the hero). |
| Smoothness | OS 5.0: "smoother motion everywhere", expressive status-bar animations (aeroplane icon glides in/out) [SRC: nothing.tech OS 5.0, Beebom] | 200-300 ms, ease-out-cubic or short springs (damping 0.85, stiffness 500). Few things move at once. |
| Character | Precise, mechanical, "instrument-like"; Glyph Matrix described as ambient, "less distraction, more meaning" [SRC: Design Milk quoting Adam Bates] | Prefer step/quantised motion (digits changing in steps, dots lighting sequentially) over bouncy overshoot. No blob morphing, no wobble. |
| Haptics | Nothing's phones are known for crisp, light, tactile haptics (marketing/press consistently; not verified in a fetched primary source in this research) [GAP] | Tick (`HapticFeedbackType.SegmentTick`/`ContextClick`, or the existing `rememberTicks()`) on switch, tab change, segmented change, ring completion. Never a long buzz. |
| Sound | Nothing ships a bespoke sound pack with Teenage Engineering, linked to the brand's origins (TE's Jesper Kouthoofd helped define the visual identity [SRC: Pei profile summary]); the system sounds are short, percussive, "synthetic click" in character [GAP: character not verified from a primary source] | App stays silent by default. If sounds are ever added: very short (<80 ms) dry clicks, off by default. |
| Reduce motion | n/a | Respect system "Remove animations": ring fills instantly, loaders become static dot glyphs. |

---

## 9. What to avoid (authenticity and legal)

Authenticity:
- Do not use Ndot everywhere. Nothing itself removed it from Settings headers and the clock in OS 3.0 after it hurt readability; keep it to one title and one hero numeral per screen.
- Do not use red as a theme colour, as a button colour, or for several elements on one screen. One rare accent.
- No Material tonal colour containers, no coloured icon bubbles, no `MaterialShapes` blobs, no cookie/clover shapes, no gradients, no glass blur, no drop shadows (the nothing.tech system uses none) [SRC].
- No rainbow category colours; no green "success". Grey vs white vs red conveys status.
- No emoji in UI, no illustrations with fills, no photo backgrounds.
- No filled-icon variants for selected state; no coloured per-feature icons.
- No mixed-case mono labels; mono is always uppercase [SRC: shadcn.io do/don't].
- Do not stack dotted dividers, hairlines and borders together; pick one separator per context.
- Do not over-fill the dot-grid texture; it should be barely visible.
- Beware low contrast: `textTertiary` on `surface` is for decoration only; ensure 4.5:1 for readable text.

Trademark / branding:
- Never use the Nothing name, "Nothing OS", "Glyph" or "Essential Space" as feature names, nor the Nothing logo, wordmark, the N-logo, or lowercase-with-parentheses product-name styling such as `phone (3)` in a way that implies affiliation. The page-level disclaimer should state V-Sync is not affiliated with Nothing (the About page already has a similar "not affiliated with VIT-AP" line).
- Do not extract or embed Ndot/NType/Lettera Mono from nothing.tech or from firmware dumps; they are proprietary or licensed (community threads note Ndot "was found by inspecting source code", not offered for download). Use Doto / Geist / Geist Mono (OFL, verify) or draw dots on Canvas.
- Describe it as "Dot style, inspired by dot-matrix and monochrome design" in the UI and store listing.
- Hex values such as `#D71921` are colours, not protectable, but Nothing publishes no official value; treat our value as our own palette.

---

## 10. Gaps and open questions

- Nothing publishes no public Settings/Weather/Clock spec. Switch geometry, row heights, radii of the OS Settings app, and any bottom-bar styling in Nothing's own apps are not documented in anything I could fetch; sections 4.1, 5.x and 7 are my extrapolations from the monochrome, dot-matrix, true-black, segmented-group and circular-tile facts above.
- Several primary pages returned errors to the fetcher (nothing.community threads, nothing.tech/pages/nothing-os-3 gave only a one-line description, Creative Bloq and 91mobiles/Android Authority OS 5.0 articles 403 or truncated). I did not find Dribbble/Behance/Mobbin or Figma-community pages through search, and found no open-source Compose kit that implements the Nothing look.
- Worth doing on a real phone (project rule: physical device over USB only, never emulators): compare against a Nothing handset's Settings app or screenshots before finalising radii and switch design.
- Decision needed from the user: nav option A, B or C (7a); pill buttons or 6 dp "web" buttons (5.8); whether the red accent dot is shown by default.

---

## 11. Suggested implementation notes (for later, not done now)

- Add a `UiStyle { Pixel, Dot }` pref; a `DotTheme` (ColorScheme + Typography + shape tokens) and a `LocalDotTokens` composition local; keep Pixel code untouched behind the style switch.
- New composables: `DotNavBar`, `DotRing(progress, threshold)`, `DotNumeral(text)`, `DotSegmentBar`, `DotSwitch`, `DotSegmented`, `DotDivider`, `MonoLabel`, `DotCard`, `DotGroup`/`DotRow`. All use `Canvas`/`drawCircle` for dots; keep composition cheap (precompute dot positions with `remember(size)`).
- Fonts: add Geist (400/500) and Geist Mono (400/500) plus Doto to `res/font`; check licences and attributions in About.
- Reuse: existing `rememberTicks()` haptics, `NavBarScrollState` hide-on-scroll, `staggerIn`, `AttendanceStanding`, hide flags, `LocalNav`.

---

## 12. Sources

Fetched and read (content used):
- Nothing OS 5.0 official page (Geist typeface, updated icons, refined Settings layouts, wallpaper-aware colours, transparent widgets, smoother motion, Micrographics / Gooey clockfaces): https://lk.nothing.tech/nothing-os
- Nothing company/product overview (llms.txt: design language summary, Glyph Matrix, monochrome with expressive colour on (a)-series): https://cl.nothing.tech/llms.txt
- Token extraction of nothing.tech (colours, type tokens, radii, spacing, borders, components): https://www.shadcn.io/design/nothing/raw and https://www.shadcn.io/design/nothing (unofficial, not endorsed by Nothing)
- Observed brand colours (Nothing Red `#D71921`, Deep Red `#B01319`, Cool Grey `#8A8A8E`) and statement that no official hex is published: https://madegooddesigns.com/nothing-brand-guidelines/
- Typefaces by Seventy Agency and Colophon Foundry (NDot, NType 82, NType 82 Mono; Lettera Mono on the web; IBM mainframe influence): https://www.fontsinuse.com/uses/59510/nothing-phone
- Monochrome icon pack (white icons in light mode, black in dark mode, forced theming): https://9to5google.com/2023/07/20/nothing-phone-2-monochrome-icon-pack/
- Nothing OS 3.0 hands-on (dot font replaced by sans, dots kept in animations, lock-screen clock options, resizable QS tiles): https://9to5google.com/2024/10/09/nothing-os-3-0-android-15-beta-hands-on/
- Nothing OS 3.0 hands-on (circular QS toggles replacing giant pills, thicker bottom brightness slider, segmented Settings, interactive dot animation engine): https://beebom.com/nothing-os-3-0-hands-on-review/
- Nothing OS 4.0 announcement (Extra Dark true black, wider QS tiles, cleaner icons): https://m.gsmarena.com/nothing_os_40_announced_with_refined_design_updated_dark_mode_and_quick_settings-news-69546.php and https://9to5google.com/2025/09/17/nothing-shows-off-android-16-update-with-redesign-extra-dark-mode-more-ai-video/
- Nothing OS 5.0 hands-on (Geist replaces Inter, Lucent translucency, new icons and spacing in Settings, expressive status-bar animation): https://gadgets.beebom.com/stories/i-tested-nothing-os-5-0-small-details-that-steal-the-show
- Glyph Matrix design intent (Adam Bates: ambient, "less distraction, more meaning"): https://design-milk.com/the-nothing-phone-3s-glyph-matrix-turns-notifications-into-pixel-art/
- Glyph Matrix developer kit (25x25 LEDs, 0-255 brightness, layers): https://github.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit
- Dot clock and interactive dot animation leak: https://www.notebookcheck.net/Carl-Pei-leaks-Nothing-OS-3-0-lock-screen-customization-teases-interactive-dot-animation-feature-of-the-operating-system.849011.0.html
- History of Nothing OS (unified dot-matrix visual language, monochrome throughout home, lock and quick settings): https://ironstike.github.io/nothing-history/nothing_os.html
- Nothing colour design team interview (colour palette work, pink derived from red with reduced saturation): https://www.wallpaper.com/tech/nothing-design-team-interview
- Essential Space layout update (For You / Library, semantic search, event markers): https://www.androidcentral.com/phones/nothing-phones/nothings-essential-space-update-puts-the-info-that-matters-to-you-front-and-center
- Nothing OS 3.0 page (one-line description only): https://nothing.tech/pages/nothing-os-3

Found in search results (summaries only; page body not fully readable):
- Carl Pei design-led strategy ("We don't do ornaments"; design book with Teenage Engineering): https://www.forbes.com/sites/davidphelan/2026/04/18/nothings-design-led-strategy-carl-pei-reveals-the-companys-philosophy/
- Nothing Phone (1) long-term review noting the Nothing font on second-level Settings items: https://www.gsmarena.com/nothing_phone_1_long_term-review-2553p5.php
- Nothing OS 3.0 sneak peek (font change, head-of-design framing): https://www.phonearena.com/news/nothing-gives-us-an-official-sneak-peek-at-nothing-os-3.0_id162965
- Ndot57 typeface thread (page did not load fully): https://nothing.community/d/104-ndot57-the-nothing-typeface
- Nothing brand guidelines reference thread (page did not load): https://nothing.community/d/60165-the-nothing-brand-guidelines-reference
- Nothing OS evolution thread (did not load): https://nothing.community/d/61774-nothing-os-evolution
- Creative Bloq, "Why Nothing designs its phones like logos" (body truncated): https://www.creativebloq.com/design/product-design/why-nothing-designs-its-phones-like-logos
- Nothing OS 5.0 coverage: https://www.91mobiles.com/reviews/nothing-os-5-hands-on/ and https://androidauthority.com/nothing-os-5-0-3702682 (403 to fetcher)

Project files read for adaptation (read-only):
- `C:\Users\saira\desktop\VIT APP\VSync-Kotlin\app\src\main\kotlin\com\minimallabs\vsync\ui\TabBar.kt`
- `C:\Users\saira\desktop\VIT APP\VSync-Kotlin\app\src\main\kotlin\com\minimallabs\vsync\feature\academics\AcademicPages.kt` (hub: `AcademicsTab`, `TileGrid`, `MorePage`)
- `C:\Users\saira\desktop\VIT APP\VSync-Kotlin\app\src\main\kotlin\com\minimallabs\vsync\feature\account\Account.kt`
- `C:\Users\saira\desktop\VIT APP\VSync-Kotlin\app\src\main\kotlin\com\minimallabs\vsync\MainActivity.kt` (tab definitions, lines 162-165)
- `C:\Users\saira\desktop\VIT APP\VSync-Kotlin\docs\PIXEL_UI_PLAN.md`
