# V-Sync, Pixel Minimal: UI plan

Goal: keep V-Sync calm and minimal, but make it feel like it belongs on a Pixel. That means
Material 3 Expressive, Material You colour, big soft shapes, Google Sans Flex and
shapes that move. The iOS liquid-glass look goes away; tonal surfaces replace it.

Inspiration: vitap-mate v3 (Material 3 Expressive, neutral surfaces, pill nav, stat tiles,
status tones, feature toggles in onboarding), Pixel Settings (segmented list groups, coloured icon
bubbles), Pixel "At a glance" (time-aware hero line), Pixel Weather / Clock (big numerals,
shape-morph decoration).

## Libraries

| Library | Why |
|---|---|
| `androidx.compose.material3:material3:1.5.0` (+ Compose BOM 2026.11.01) | Stable Expressive APIs: `MaterialExpressiveTheme`, `MaterialShapes` + shape morphing, `LoadingIndicator`, wavy progress, expressive buttons, `MotionScheme.expressive()`. |
| `androidx.graphics:graphics-shapes` | `RoundedPolygon` / `Morph` behind cookie, clover, sunny and pill blobs. |
| `com.materialkolor:material-kolor` | Seed-colour palettes (Cobalt, Mint, Sage, Sand, Coral, Rose, Lilac) and the fallback for Android 11 and below. |
| Material You `dynamicColorScheme` (platform) | On Android 12+ the default palette follows the wallpaper, like Pixel apps. |
| Google Sans Flex (OFL, static 400 / 500 / 600 / 700) | The Pixel typeface. Replaces Instrument Sans + Inter. |
| Material Icons **Rounded** (`material-icons-extended`) | Rounded glyphs that match Pixel's icon style. Replaces Lucide. |
| Removed: Kyant Backdrop (liquid glass), Lucide | Not Pixel. Glass call sites keep their API but draw tonal surfaces. |

## Design tokens

- **Colour**: nine palettes (below), picked in Onboarding and Appearance. Dark by default, and dark is always pure black (OLED, no toggle). Status tones (on track / edge / danger) stay semantic and tonal.
- **Surfaces**: page = `surface`; cards = `surfaceContainer`; no borders, no shadows. Contrast comes from tone, not lines.
- **Shape**: cards 28 dp; list rows 28 dp at the ends and 6 dp between (Pixel Settings "segmented" lists); buttons fully rounded and squaring up on press; icon tiles are `MaterialShapes` blobs (Cookie, Clover, Sunny, Flower, Gem...).
- **Type**: Google Sans Flex. Hero numerals 45-57 sp weight 500; titles 28 sp; body 16 sp; labels 12 sp. The Text size slider still works.
- **Navigation**: floating pill bar. Icons only, no labels: a tonal pill slides behind the selected icon. Back button is a tonal circle.

## Palettes

Every palette is a full Material scheme (primary, secondary, tertiary and neutral surfaces tinted by the seed), light and dark. Seeds are spread around the colour wheel so each is clearly different; the style sets how bold it is.

| Key | Name | Seed | Style | Feel |
|---|---|---|---|---|
| `pixel` (default) | Pixel | Wallpaper (Android 12+), else `#3F6FDB` | Dynamic / Tonal spot | Matches the phone, like Pixel's own apps |
| `cobalt` | Cobalt | `#2F6BFF` | Vibrant | Crisp Google blue |
| `mint` | Mint | `#1FA58A` | Vibrant | Fresh teal-green |
| `sage` | Sage | `#4F7F5F` | Tonal spot | Calm, earthy green |
| `sand` | Sand | `#B08A3E` | Tonal spot | Warm gold-beige |
| `coral` | Coral | `#E0674F` | Expressive | Warm orange-red |
| `rose` | Rose | `#D6457A` | Expressive | Playful pink |
| `lilac` | Lilac | `#7B6CD9` | Expressive | Soft violet |
| `mono` | Mono | n/a | Neutral | The original black-and-white look |

Onboarding and Appearance show each as a round swatch (primary, secondary and tertiary quarters), so the choice is visual. The whole app re-colours instantly. Old saved themes (`blue`, `sky`, ...) fall back to Pixel.

## Motion and micro-interactions

Subtle, short, never blocking. Springs come from `MotionScheme.expressive()`.

| Where | What |
|---|---|
| Every tappable card and tile | Press-scale to 0.97, spring release |
| Buttons | Expressive: corners square up while pressed |
| Switches, segmented controls, day pills, tab bar | Haptic tick; the selection slides (spring) instead of jumping |
| Tab bar | A pill slides behind the selected icon, icon swaps outline to filled |
| Lists and cards on first show | Staggered fade + 12 dp rise (40 ms per item, first 8 only) |
| Big numbers (attendance %, countdown, GPA) | Count up from 0 once when they first appear |
| Progress bars and rings | Fill in from 0; wavy only for live things (class on now) |
| Class slider | Neighbouring cards scale to 0.92 and fade as you swipe |
| Day change in Timetable | List slides in the direction of the tapped day |
| Page change | Shared-axis slide + fade |
| Loading | Morphing `LoadingIndicator`, never a bare spinner |
| Empty state / hero | One slow breathing blob (morphs between two shapes) |
| Toggling a feature in Onboarding | Switch gets a check thumb, row eases in |

## Pages

### Shell
- **Tab bar** (`TabBar.kt`): floating `surfaceContainerHigh` capsule, 4 tabs. Icons only; the selected one sits on a sliding `secondaryContainer` pill. Haptic tick. Hides under the keyboard.
- **Page** (`Common.kt`): tonal circular back button + big title (28 sp), bottom inset for the bar.

### Onboarding (5 slides)
1. **Welcome**: a breathing blob (Cookie to Sunny) holding the logo, "Your VTOP, made calm."
2. **At a glance**: four icons in four different blobs (attendance, timetable, marks, mess).
3. **Pick your look**: the nine palette swatches in a grid, plus Dark / Light / System. The app re-colours live behind the slide.
4. **Make it yours** (like vitap-mate): switches for *Class slider* (on), *Countdowns* (off), *Mess menu* (on), then which Academics pages to show: Calendar, Grades, Biometric log, Digital assignments, Outing, Faculty info, Open VTOP. Everything can be changed later in Account > Customization.
5. **Yours alone**: privacy note, "Get started".
Page indicator is a stretching pill. One filled button. No glass.

### Login / OTP
Centered logo in a breathing Cookie, big "Welcome back" title, filled-tonal text fields with 20 dp corners, one wide pill button. OTP sheet: six-cell code row, each cell a tonal rounded square, `LoadingIndicator` while verifying.

### For You (Home)
1. **No header.** Home starts straight with the class slider: no title, no greeting (the greeting lives on the Account page).
2. **Class slider** (on by default; it replaces the countdowns): a swipeable pager of today's classes, opening on the one on now or the next. Each card is a large tonal card: time range, course name 24 sp, room, a THEORY / LAB chip (lab = tertiary, theory = secondary, on now = primary). The class on now shows a **wavy progress** with "34 min left"; later ones say "in 1 h 10 min". Neighbours scale down and fade. Stretching dots sit underneath. Empty days say "No classes today" with a blob.
3. **Countdowns** are **off by default** (turn on in Onboarding or Account > Customization). When on they sit under the slider as a snap pager of tonal cards with a big counting-up numeral.
4. **Mess menu** (can be switched off): meal chips (Breakfast / Lunch / Snacks / Dinner), the meal on now preselected, dishes in a segmented list.

### Timetable
Kept as it was before the redesign (day letters in circles, summary line, Morning / Afternoon lists, expandable class rows), by request. Only the shared theme (font, colours, chips) applies to it.

### Academics (hub)
Bento grid: **Attendance** and **Marks** are wide cards, the rest are square tiles. Each tile has a different `MaterialShapes` icon blob in rotating tonal colours (primary, secondary, tertiary containers). List view toggle still works (segmented list).

### Attendance
- **Hero**: big overall percentage with a wavy ring, "x courses safe, y at the edge, z below 75".
- Theory / Lab as a connected pill control.
- **Course cards** sorted by risk: course name, code, `attended/total`, a bar with a 75 % tick, big percentage in the status colour (counts up), and one advice line ("Can skip 2" / "Attend 3 more"). Status is tonal (container + on-container).
- **Calculator page**: big ring, steppers as +/- buttons, history as a segmented list with present / absent chips.
- **Skip planner**: same segmented groups, tonal pickers.

### Marks, Grades, Exams, Biometric, Faculty, Outing, DA, GPA, Course page, Calendar
Inherit the new primitives (segmented groups, tonal cards, chips, loaders). Specific upgrades: Marks gets a stacked score bar per course; Exam schedule gets a date blob; Calendar gets rounded-square day cells with tonal event colours.

### Account
Pixel Settings style. **The greeting lives here and only here**: date, "Good evening" at 30 sp (no name: VTOP lists the surname first) and a small time-of-day blob (Sunny by day, Cookie at dusk, Clover at night). Under it a big Cookie avatar (initials), the name, and the semester as a tonal chip that opens the semester sheet. Segmented list groups with tonal icon bubbles. Appearance page: palette swatches, Dark / Light / System, text size, app icon.

## Build order

1. Foundation: dependencies, fonts, theme, shapes, common widgets, glass removal, icons, motion helpers.
2. Shell: tab bar and root.
3. Onboarding (5 slides) + Login.
4. Home (greeting, class slider, optional countdowns, mess).
5. Timetable.
6. Academics hub.
7. Attendance (+ calculator, skip planner).
8. Account + Appearance + Customization.
9. Remaining pages polish pass.
10. Build, install on the real phone over USB, check and correct.
