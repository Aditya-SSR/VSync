# Nothing-style UI for VSync: library and technique research

Date: 2026-12-09. Scope: research only, no project code touched. All snippets in section 3 and 5 were compiled in a scratch copy of the project (Gradle offline, `:app:compileDebugKotlin`) and the icon dependency was measured with a real R8 release build (section 2.3). Nothing here has been run on a phone yet (project rule: real device over USB only), so visual results and haptic feel are untested.

## 0. Recommendation in one screen

| Area | Decision |
|---|---|
| Icons | Add ONE dependency: `com.composables:icons-lucide-cmp:2.2.1` (ISC). Re-stroke to 1.5 at runtime with the `restroked()` helper (section 2.4). R8 cost measured: **+16 KB** for 39 icons. Optional second source: a subsetted Material Symbols variable font (18 to 97 KB) if you want a true weight axis. |
| Dot rendering | Hand-write (about 150 lines, compiled): `DotRing`, `DotBar`, `SegmentBar`, `dottedDivider`, `dotGrid`, `DotMatrixText`. Use `android.graphics.Canvas.drawPoints` with a round cap: one native call per layer, zero allocation per frame. No library exists worth depending on (section 3.5). |
| Dot-matrix type | Ship **Doto** (OFL, Google Fonts, variable, 6x10 dot matrix) subset to ASCII: 131 KB (71 KB if you pin the roundness axis). Use real `Text` for anything textual (accessibility, font scale); use the canvas `DotMatrixText` only for animated numerals. |
| Mono labels | Space Mono Regular (OFL, 99 KB) for uppercase labels. Nothing's own Ndot/NType/Lettera Mono are proprietary; do not ship them. |
| AGSL | Do not make it the primary path. `drawPoints` covers everything at minSdk 24 with one code path. Use AGSL (API 33+) only for full-screen or filter-style effects (halftone/dot-matrix filter on arbitrary content), with the `drawPoints` fallback. |
| Theming | Hybrid: swap `MaterialTheme` slots (ColorScheme, Shapes, MotionScheme, Typography) per style so every Material component follows for free, plus one `staticCompositionLocalOf<StyleTokens>` for what Material has no slot for (hairline borders, dotted separators, icon stroke, dot-matrix numerals). Never dynamic colour for Nothing: build the scheme by hand. |
| Motion | No springs, no overshoot. 60 to 180 ms, linear or `cubic-bezier(0.2, 0, 0, 1)`; dot fills as a linear integer count. Implement `MotionScheme` once so Material components inherit it (compiled). |
| Haptics | Keep Compose `HapticFeedbackType` (it already routes through `ViewCompat` with documented fallbacks). Add `VibrationEffect.Composition` LOW_TICK runs only behind a primitive-support check (needs the `VIBRATE` permission, not currently in the manifest). |
| Skip | Phosphor KMP libs (stale or GPL), Remix (custom licence since Jan 2026), Iconoir/Solar Compose wrappers (tiny, unmaintained), Haze/blur and grain for v1, Glance (the app uses RemoteViews). |

## 1. What the project already has (read from source)

- `app/build.gradle.kts`: **minSdk 24** (not 26), targetSdk 36, compileSdk 37, AGP 9.2.1, Kotlin 2.4.10, Compose BOM 2026.09.00 (ui 1.13.x), `material3:1.5.0`, `material-icons-extended` (BOM-pinned **1.7.8**, last release 2025-02-12, frozen), `graphics-shapes:1.1.0`, `material-kolor:5.0.1`, R8 + resource shrinking on release, ABIs arm64-v8a / armeabi-v7a / x86_64. A newer BOM 2026.12.00 exists but maps to the same ui 1.13.1 / material3 1.5.0, so no gain for this work.
- `ui/Lucide.kt` is **not Lucide**. It is a 40-member facade object whose members are named after Lucide icons (`House`, `CalendarDays`, ...) but each getter returns a Material Icons **Rounded** vector (`val House get() = Icons.Rounded.Home`). So there is no usable Lucide subset in the repo; what it gives you is a clean seam: 58 call sites go through `Lucide.X`. Another about 103 distinct `Icons.Rounded/Filled/Outlined.*` are used directly in 23 files (so a Nothing icon set needs about 100 entries, not 40).
- Name check: 39 of the 40 facade names exist verbatim in `com.composables:icons-lucide-cmp` (checked against its sources jar). Only `Fingerprint` differs (`FingerprintPattern`).
- `ui/Theme.kt`: `MaterialExpressiveTheme` with hard-coded `PixelShapes`, typography, `MotionScheme.expressive()`; colour from `material-kolor` seeds (the system wallpaper scheme is not actually used, so "disable dynamic colour" is already the status quo); an existing `monoScheme()` (soft greys, not pure black/white); `LocalStatus`, `LocalTones` locals; top-level shape constants `CardShape` (25 uses), `GroupShape` (4), `TileShape` (1), `CardRadius` (4), `InnerRadius` (2).
- `ui/Motion.kt`: `pressScale` (spring 0.97), `Ticks` wrapper over Compose `HapticFeedbackType` (SegmentTick, ToggleOn/Off, Confirm, Reject). No `VIBRATE` permission in the manifest (not needed for Compose haptics).
- `ui/Glass.kt`: glass already removed, flat tonal surfaces. No blur/Haze in use.
- Widget: `feature/widget/ClassWidget.kt` + `res/xml/upcoming_class_widget_info.xml` use classic RemoteViews, not Glance.

## 2. Icons

### 2.1 Candidates (verified where marked)

"Nothing look" = thin, uniform mono-weight, geometric line icons on a 24 grid. The ranking is my design judgement, the data columns are verified.

| Rank | Set | Compose artifact (verified on Maven Central) | Licence | Stroke control | Size / shrink | Notes |
|---|---|---|---|---|---|---|
| 1 | **Lucide** (v1.89.0 upstream, 2026-12-08, 1,695 icons) | `com.composables:icons-lucide-cmp:2.2.1` (2025-12-18). Resolves to the Android variant (`icons-lucide-cmp-android`, 5.5 MB aar, 1,665 icons) in an Android-only app. Alternative `icons-lucide-android:2.2.1` = XML VectorDrawables (695 KB aar). | ISC (verified in repo LICENSE) | ImageVector flavour: strokes are real strokes (`strokeLineWidth = 2f`, round cap/join), so `restroked()` can rewrite them at runtime. XML flavour: `android:strokeWidth="2.0"` baked per path, not changeable at runtime. | **Measured: +16,384 B in a release APK for 39 icons** (10,127,448 to 10,143,832 B). Each icon is a top-level `Lucide.X` getter with a cached backing field, so R8 removes the other 1,626. | Best name match with the existing facade. Default stroke 2 is too heavy, use 1.25 to 1.5. Lib lags upstream (built Dec 2025). |
| 2 | **Material Symbols Outlined / Sharp**, variable font, wght 100 to 700 | No dependency needed: subset Google's font yourself (section 2.5). Prebuilt alternative `io.github.hlcaptain:symbols-material-outlined-android:2.2.0` (4.6 MB aar, ships whole font, API 26+ for axes). | Apache-2.0 | True weight axis (100 to 700), FILL 0/1 (great for selected tab state), GRAD, optical size. | **Measured subset**: 40 glyphs, all axes 96,608 B; wght 100 to 400 only 17,864 B; plus FILL 20,668 B. Fonts do not shrink per glyph at runtime, so you subset at build time. | Same glyph vocabulary as the Material icons the app already uses, so mapping is nearly 1:1. Axes need API 26+; API 24/25 render weight 400 (acceptable fallback). Sharp at wght 200 to 300 is, in my judgement, closest to Nothing's squared terminals. |
| 3 | **Phosphor** (Thin / Light / Regular / Bold / Fill / Duotone) | `com.adamglin:phosphor-icon:1.0.0` (2024-11-20, android aar **26.7 MB**, KMP, 31 stars); `io.github.dev778g-me:phosphoricon-compose-android:1.0.5` (2026-05-09, 6 stars). **Avoid** `io.github.cortenaui:phosphor_icons:1.1.0` (GPL-3.0, would infect the app). Upstream `phosphor-icons/core` v2.0.8 (2024-02-01, MIT). | MIT (upstream and the two libs) | Native weights; approx. Thin 0.75 px, Light 1.1 px, Regular 1.5 px on a 24 grid (derived from Phosphor's 256-unit grid from memory, not re-verified). | R8 should shrink like Lucide but I did not measure it. Huge aar, tiny community libs. | Great look, weak supply chain. Prefer vendoring the 40 to 100 SVGs you need (Composables CLI / site exports Kotlin ImageVectors, MIT). |
| 4 | **Iconoir** | `io.github.alvarordev:iconoir-compose:0.2.0` (2026-09-29, 0 stars) | MIT (upstream) | Default stroke 1.5 upstream | Unmeasured | Very Nothing-like drawing; wrapper too immature, vendor SVGs instead. |
| 5 | **Tabler** (v3.56.0 upstream, 2026-12-07) | `com.composables:icons-tabler-outline-android:2.2.1` (XML, 2.19 MB aar) or `icons-tabler-outline-cmp` | MIT | XML: fixed 2. | Resource shrinker drops unused drawables. | Huge set (5,900+), stroke 2 default, slightly busier than Lucide. |
| 6 | **Feather** | `com.composables:icons-feather-android:2.2.1` (112 KB, 287 icons) | MIT | fixed 2 | tiny | Upstream last push 2025-03-11; essentially a subset of Lucide. Skip. |
| 7 | **Solar** (Linear style) | only unofficial wrappers (e.g. `WolfeLeo2/solar-icons-compose`, 0 stars) | upstream README states none; Iconify lists CC BY 4.0 (not verified here) | n/a | n/a | Skip: licence unclear, no maintained artifact. |
| 8 | **Remix Icon** | wrappers only | **custom "Remix Icon License v1.0", changed Jan 2026** | none (filled outlines) | n/a | Skip. |
| baseline | `material-icons-extended:1.7.8` (what you use) | in BOM | Apache-2.0 | none (Rounded, weight 400, filled shapes) | R8 already shrinks it | Frozen since Feb 2025; cannot do thin weights. |

### 2.2 Does `Lucide.kt` already contain a usable subset?

No. Zero Lucide geometry is in the repo (see section 1). Its value is the 40 stable names. The plan: keep the object as the API surface for the Pixel style, add a Nothing implementation with the same member names, and pick between them through a CompositionLocal (section 4.3).

### 2.3 Measured R8 result (reproducible)

Scratch copy of the project, release build with R8 + shrinkResources, debug-signed:

| Build | APK bytes |
|---|---|
| baseline | 10,127,448 |
| + `icons-lucide-cmp:2.2.1`, 39 icons referenced and passed through `restroked(1.5f)` | 10,143,832 (**+16,384**) |

So tree-shaking of per-icon extension getters works; the 5.5 MB library does not bloat the release APK. Debug builds do carry the whole library (more dex, slower debug install).

For the XML flavour (`icons-lucide-android`), shrinking relies on the resource shrinker; the HLCaptain project documents the same for its drawables, and I did not measure it. Per icon it is about 420 B vs about 3.3 KB for the ImageVector class (aar size / icon count), but you lose runtime stroke control. For a style switch the ImageVector flavour is the better trade.

### 2.4 Stroke control for any stroke-based ImageVector (compiled)

`ImageVector` is immutable, but its tree is public, so a copy with a new stroke width is a few lines. Memoise with `remember(icon, width)` at the call site (or keep a small `HashMap` in the icon set object).

```kotlin
fun ImageVector.restroked(width: Float = 1.5f, cap: StrokeCap? = null, join: StrokeJoin? = null): ImageVector {
    val b = ImageVector.Builder(
        name = name, defaultWidth = defaultWidth, defaultHeight = defaultHeight,
        viewportWidth = viewportWidth, viewportHeight = viewportHeight,
        tintColor = tintColor, tintBlendMode = tintBlendMode, autoMirror = autoMirror,
    )
    fun copy(node: VectorNode) {
        when (node) {
            is VectorPath -> b.addPath(
                pathData = node.pathData, pathFillType = node.pathFillType, name = node.name,
                fill = node.fill, fillAlpha = node.fillAlpha,
                stroke = node.stroke, strokeAlpha = node.strokeAlpha,
                strokeLineWidth = if (node.stroke != null) width else node.strokeLineWidth,
                strokeLineCap = cap ?: node.strokeLineCap, strokeLineJoin = join ?: node.strokeLineJoin,
                strokeLineMiter = node.strokeLineMiter,
                trimPathStart = node.trimPathStart, trimPathEnd = node.trimPathEnd, trimPathOffset = node.trimPathOffset,
            )
            is VectorGroup -> {
                b.addGroup(node.name, node.rotation, node.pivotX, node.pivotY, node.scaleX, node.scaleY,
                    node.translationX, node.translationY, node.clipPathData)
                node.forEach(::copy)
                b.clearGroup()
            }
        }
    }
    root.forEach(::copy)
    return b.build()
}
```

Look tuning (judgement, test on device): stroke 1.5 at 24 dp; 1.25 at 20 dp and below; `cap = StrokeCap.Butt` and `join = StrokeJoin.Miter` for a harder, more technical feel versus Lucide's round default. Keep stroke visually constant across sizes by scaling the width with `size / 24`.

### 2.5 Material Symbols as a subsetted variable font (measured + compiled)

Source: `google/material-design-icons/variablefont/MaterialSymbolsOutlined[FILL,GRAD,opsz,wght].ttf` (10.7 MB; axes FILL 0..1, GRAD -50..200, opsz 20..48, wght 100..700) and the matching `.codepoints` file. Build step (fontTools 4.68 was used):

```python
f = TTFont(src); subset.Subsetter(opts).populate(unicodes=[...codepoints...]).subset(f)   # layout_features=["*"]
f = instancer.instantiateVariableFont(f, {"opsz": 24, "GRAD": 0, "wght": (100, 400)})   # keeps wght + FILL
```

Result for 40 glyphs: 96.6 KB with all axes, 20.7 KB (wght 100..400 + FILL), 17.9 KB (wght only). Render by code point (not ligature name) so there is no dependency on shaping features:

```kotlin
@Composable
fun SymbolGlyph(codePoint: Int, fontRes: Int, description: String?, modifier: Modifier = Modifier,
                weight: Int = 200, fill: Float = 0f, size: Dp = 24.dp, color: Color = Color.Unspecified) {
    val family = remember(fontRes, weight, fill) {
        FontFamily(Font(fontRes, variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.Setting("FILL", fill))))
    }
    Text(String(Character.toChars(codePoint)),
        modifier.semantics { if (description != null) contentDescription = description },
        color = color, style = TextStyle(fontFamily = family, fontSize = size.value.sp))
}
```

Caveats: API 26+ for variation axes (24/25 fall back to weight 400, it is a design degrade not a crash); it is `Text`, so it does not fit `Icon(imageVector=...)` slots (Material components that take an `ImageVector`, e.g. `NavigationBarItem` icon lambdas are fine because they take composables; `IconButton` content is fine too). The font approach is better for the two-state (outline to filled) tab bar through the FILL axis.

### 2.6 Icons recommendation

1. Primary: Lucide via `icons-lucide-cmp`, restroked, behind an `IconSet` interface (section 4.3). Cover the extra 60 Material-only icons with Lucide equivalents (Lucide has 1.6 k, so near-total coverage; do a one-time mapping table).
2. If the stroke look is not "Nothing" enough on device, try the Symbols subset (Sharp, wght 200 to 300) with the same interface. The interface makes the two interchangeable.
3. Dot-matrix glyphs (battery, signal, loading) are not icons: draw them with the section 3 primitives.

## 3. Dot-matrix rendering

### 3.1 Techniques compared

| Technique | API | Draw calls for N dots | Works at minSdk 24 | Verdict |
|---|---|---|---|---|
| `drawCircle` in a loop | `DrawScope.drawCircle` | N | yes | Fine up to about 100 dots (a 60-dot ring is trivially OK), but N JNI/Skia calls per frame when animated. |
| `drawPoints(Points, strokeCap = Round)` via Compose | `DrawScope.drawPoints(List<Offset>, ...)` | 1 | yes | Simple. Allocates a float array per call internally (boxed `List<Offset>`), so cache nothing but also avoid per-frame lists. |
| **`nativeCanvas.drawPoints(FloatArray, offset, count, Paint)` with `Paint.Cap.ROUND`** | `android.graphics.Canvas` | **1 per colour layer** | yes | **Recommended.** Precompute the `FloatArray` once in `drawWithCache`; fill state = two calls with different offset/count windows into the same array. Zero allocation per frame. Android-only, which is fine here. |
| `PathEffect.dashPathEffect(floatArrayOf(0.01f, d + gap))` + `StrokeCap.Round` | Compose | 1 | yes | Good for straight dotted rules only; ends are not centred; the "zero-length dash + round cap" trick is reported to misrender on some devices (Kotlin Slack thread on emulator vs device), so test on hardware before using it. A path-based dotted ring needs `PathMeasure` and does not give per-dot colour. Not recommended as the main path. |
| AGSL `RuntimeShader` + `ShaderBrush` | API 33+ | 1 (per-pixel math) | **no** (needs fallback) | Right tool for full-screen dot grids that animate, a dot-matrix filter over arbitrary content via `RenderEffect.createRuntimeShaderEffect`, or halftone. Overkill for 60 to 1,500 static dots. |
| Doto font as `Text` | font | 0 extra | yes | Best for any textual dot-matrix (accessibility, font scale, selection, RTL not needed). |

Performance rules that matter more than the primitive you pick:

1. Pass animated values as lambdas (`progress: () -> Float`) and read them **inside the draw block**. Then the animation only invalidates draw, never recomposes. A `State<Float>` read in the composable body defeats this.
2. Build geometry in `drawWithCache` (re-runs only when size or captured params change) and keep per-frame work to the `drawPoints` calls.
3. Static backgrounds (`dotGrid`) are recorded once into the render node and replayed by the GPU; they cost nothing per frame unless something invalidates their layer. Put frequently animated content (ring progress) in its own composable so it does not invalidate the grid.
4. One paint per colour: lit dots, unlit dots, optionally a red "alert" layer. Three calls cover almost any Nothing widget.
5. Draw dots in device pixels via `Dp.toPx()`; keep dot diameter at least 2 px or it shimmers on animation. Snap pitch to whole pixels for the crispest matrix.
6. I did not benchmark frame times (no device attached). The claims above are API-level reasoning: one Skia call per layer versus N.

### 3.2 Compiled snippets (full source, copy as `ui/nothing/NothingDots.kt`)

Includes: `DotRing` (dotted circular progress), `DotBar` (dotted linear bar), `SegmentBar` (battery-like), `Modifier.dottedDivider`, `Modifier.dotGrid`, `DotMatrixText` (5x7 digits, colon, dot, percent, minus), `Modifier.dotFieldShader` (AGSL) + `Modifier.dotBackground` (automatic fallback), `stepEasing`, `animateDotCount`, and `Vibrator.dotFillBuzz` (section 5).

Usage:

```kotlin
// progress ring with the number in the middle
val p by animateFloatAsState(attendance / 100f, tween(360, easing = LinearEasing))
DotRing(progress = { p }, modifier = Modifier.size(120.dp), dots = 60, dotSize = 3.dp) {
    DotMatrixText("${(p * 100).roundToInt()}%", dot = 3.dp, gap = 1.5.dp)
}
DotBar({ 0.65f }, Modifier.fillMaxWidth(), dots = 28)
SegmentBar({ 0.8f }, Modifier.fillMaxWidth().height(10.dp), segments = 20)
Box(Modifier.fillMaxWidth().height(4.dp).dottedDivider(MaterialTheme.colorScheme.outlineVariant))
Box(Modifier.fillMaxSize().dotBackground(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)))
```

Notes: `DotRing`/`DotBar` rebuild their cache when a colour parameter changes (new lambda identity), which is only on recomposition, not per frame. The semantics blocks expose `progressBarRangeInfo` so TalkBack reads it as a progress bar. `DotMatrixText` sets `contentDescription = text`.

```kotlin
package com.minimallabs.vsync.ui.nothing

import android.graphics.Paint
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

// ---------------------------------------------------------------- shared helpers

/** One dot layer: a pre-built FloatArray of x,y pairs and a round-cap Paint. Zero allocation per frame. */
private fun dotPaint(color: Color, diameterPx: Float) = Paint().apply {
    isAntiAlias = true
    strokeCap = Paint.Cap.ROUND      // with drawPoints, ROUND cap = filled circle
    strokeWidth = diameterPx
    this.color = color.toArgb()
}

private fun android.graphics.Canvas.dots(pts: FloatArray, fromDot: Int, count: Int, paint: Paint) {
    if (count > 0) drawPoints(pts, fromDot * 2, count * 2, paint)   // offset/count are in floats
}

// ---------------------------------------------------------------- 1. dotted circular progress

/**
 * Nothing-style dotted ring. [progress] is a lambda so animating it only re-DRAWS (no recomposition).
 * Two native drawPoints calls per frame, whatever the dot count.
 */
@Composable
fun DotRing(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    dots: Int = 60,
    dotSize: Dp = 3.dp,
    activeColor: Color = MaterialTheme.colorScheme.onSurface,
    trackColor: Color = activeColor.copy(alpha = 0.18f),
    startAngleDeg: Float = -90f,
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(
        modifier
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress().coerceIn(0f, 1f), 0f..1f) }
            .drawWithCache {
                val d = dotSize.toPx()
                val r = size.minDimension / 2f - d / 2f
                val cx = size.width / 2f
                val cy = size.height / 2f
                val pts = FloatArray(dots * 2)
                for (i in 0 until dots) {
                    val a = Math.toRadians(startAngleDeg + 360.0 * i / dots)
                    pts[2 * i] = cx + (r * cos(a)).toFloat()
                    pts[2 * i + 1] = cy + (r * sin(a)).toFloat()
                }
                val on = dotPaint(activeColor, d)
                val off = dotPaint(trackColor, d)
                onDrawBehind {
                    val filled = (progress().coerceIn(0f, 1f) * dots).roundToInt()
                    drawIntoCanvas { c ->
                        c.nativeCanvas.dots(pts, filled, dots - filled, off)
                        c.nativeCanvas.dots(pts, 0, filled, on)
                    }
                }
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

// ---------------------------------------------------------------- 2. dotted / segmented bars

/** Horizontal dotted bar: [dots] round dots across the width, the first `progress * dots` are lit. */
@Composable
fun DotBar(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    dots: Int = 24,
    dotSize: Dp = 4.dp,
    activeColor: Color = MaterialTheme.colorScheme.onSurface,
    trackColor: Color = activeColor.copy(alpha = 0.18f),
) {
    Box(
        modifier
            .height(dotSize)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress().coerceIn(0f, 1f), 0f..1f) }
            .drawWithCache {
                val d = dotSize.toPx()
                val step = if (dots > 1) (size.width - d) / (dots - 1) else 0f
                val pts = FloatArray(dots * 2)
                for (i in 0 until dots) { pts[2 * i] = d / 2f + step * i; pts[2 * i + 1] = size.height / 2f }
                val on = dotPaint(activeColor, d)
                val off = dotPaint(trackColor, d)
                onDrawBehind {
                    val filled = (progress().coerceIn(0f, 1f) * dots).roundToInt()
                    drawIntoCanvas { c ->
                        c.nativeCanvas.dots(pts, filled, dots - filled, off)
                        c.nativeCanvas.dots(pts, 0, filled, on)
                    }
                }
            },
    )
}

/** Battery-like segmented bar: square (or slightly rounded) cells with a gap. */
@Composable
fun SegmentBar(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    segments: Int = 20,
    gap: Dp = 2.dp,
    activeColor: Color = MaterialTheme.colorScheme.onSurface,
    trackColor: Color = activeColor.copy(alpha = 0.15f),
) {
    Canvas(
        modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress().coerceIn(0f, 1f), 0f..1f) },
    ) {
        val g = gap.toPx()
        val w = (size.width - g * (segments - 1)) / segments
        val lit = floor(progress().coerceIn(0f, 1f) * segments + 0.0001f).toInt()
        for (i in 0 until segments) {
            drawRect(
                color = if (i < lit) activeColor else trackColor,
                topLeft = androidx.compose.ui.geometry.Offset(i * (w + g), 0f),
                size = androidx.compose.ui.geometry.Size(w, size.height),
            )
        }
    }
}

// ---------------------------------------------------------------- 3. dotted divider + dot grid

/** A 1-dot-thick dotted rule drawn as ONE drawPoints call. Put it on a Spacer/Box of any width. */
fun Modifier.dottedDivider(
    color: Color,
    dotSize: Dp = 2.dp,
    gap: Dp = 4.dp,
): Modifier = this.drawWithCache {
    val d = dotSize.toPx()
    val pitch = d + gap.toPx()
    val n = ((size.width + gap.toPx()) / pitch).toInt().coerceAtLeast(1)
    val used = n * pitch - gap.toPx()
    val x0 = (size.width - used) / 2f + d / 2f          // centre the run so both ends look even
    val y = size.height / 2f
    val pts = FloatArray(n * 2) { if (it % 2 == 0) x0 + (it / 2) * pitch else y }
    val paint = dotPaint(color, d)
    onDrawBehind { drawIntoCanvas { it.nativeCanvas.dots(pts, 0, n, paint) } }
}

/** Dot-grid page background (the classic Nothing canvas). Cached per size; static, so it is recorded once. */
fun Modifier.dotGrid(
    color: Color,
    spacing: Dp = 16.dp,
    dotSize: Dp = 1.5.dp,
): Modifier = this.drawWithCache {
    val s = spacing.toPx()
    val cols = (size.width / s).toInt() + 1
    val rows = (size.height / s).toInt() + 1
    val pts = FloatArray(cols * rows * 2)
    var k = 0
    for (r in 0 until rows) for (c in 0 until cols) { pts[k++] = c * s + s / 2f; pts[k++] = r * s + s / 2f }
    val paint = dotPaint(color, dotSize.toPx())
    onDrawBehind { drawIntoCanvas { it.nativeCanvas.dots(pts, 0, cols * rows, paint) } }
}

// ---------------------------------------------------------------- 4. dot-matrix numerals (5x7)

private val GLYPHS: Map<Char, List<String>> = mapOf(
    '0' to listOf(".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###."),
    '1' to listOf("..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."),
    '2' to listOf(".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"),
    '3' to listOf(".###.", "#...#", "....#", "..##.", "....#", "#...#", ".###."),
    '4' to listOf("...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."),
    '5' to listOf("#####", "#....", "####.", "....#", "....#", "#...#", ".###."),
    '6' to listOf("..##.", ".#...", "#....", "####.", "#...#", "#...#", ".###."),
    '7' to listOf("#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."),
    '8' to listOf(".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."),
    '9' to listOf(".###.", "#...#", "#...#", ".####", "....#", "...#.", ".##.."),
    ':' to listOf(".", ".", "#", ".", "#", ".", "."),
    '.' to listOf(".", ".", ".", ".", ".", ".", "#"),
    '%' to listOf("##..#", "##.#.", "...#.", "..#..", ".#...", ".#.##", "#..##"),
    '-' to listOf(".....", ".....", ".....", "#####", ".....", ".....", "....."),
    ' ' to listOf("..", "..", "..", "..", "..", "..", ".."),
)

/**
 * Real dot-matrix text. Unlit dots are drawn faintly (that is what makes it read as a display).
 * Digits, ':' '.' '%' '-' ' ' only. For arbitrary text use the Doto font instead (see report).
 */
@Composable
fun DotMatrixText(
    text: String,
    modifier: Modifier = Modifier,
    dot: Dp = 4.dp,
    gap: Dp = 2.dp,
    charGap: Int = 1,                       // blank columns between characters
    activeColor: Color = MaterialTheme.colorScheme.onSurface,
    inactiveColor: Color = activeColor.copy(alpha = 0.10f),
) {
    val cols = text.sumOf { (GLYPHS[it] ?: GLYPHS[' ']!!)[0].length + charGap } - charGap
    val pitch = dot + gap
    Box(
        modifier
            .size(pitch * cols - gap, pitch * 7 - gap)
            .semantics { this.contentDescription = text }
            .drawWithCache {
                val d = dot.toPx(); val p = pitch.toPx()
                val onPts = ArrayList<Float>(); val offPts = ArrayList<Float>()
                var x0 = 0
                for (ch in text) {
                    val g = GLYPHS[ch] ?: GLYPHS[' ']!!
                    for (r in 0 until 7) for (c in g[r].indices) {
                        val list = if (g[r][c] == '#') onPts else offPts
                        list += (x0 + c) * p + d / 2f; list += r * p + d / 2f
                    }
                    x0 += g[0].length + charGap
                }
                val on = onPts.toFloatArray(); val off = offPts.toFloatArray()
                val pOn = dotPaint(activeColor, d); val pOff = dotPaint(inactiveColor, d)
                onDrawBehind {
                    drawIntoCanvas { c ->
                        c.nativeCanvas.dots(off, 0, off.size / 2, pOff)
                        c.nativeCanvas.dots(on, 0, on.size / 2, pOn)
                    }
                }
            },
    )
}

// ---------------------------------------------------------------- 5. AGSL (API 33+) dot field

private const val DOT_FIELD_AGSL = """
uniform float spacing;
uniform float radius;
uniform float4 tint;          // premultiplied rgba
half4 main(float2 p) {
    float2 c = (floor(p / spacing) + 0.5) * spacing;
    float a = 1.0 - smoothstep(radius - 0.5, radius + 0.5, distance(p, c));
    return half4(tint * a);
}
"""

/** Same look as [dotGrid], computed per pixel on the GPU. Worth it only for animated/full-screen/filter effects. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun Modifier.dotFieldShader(color: Color, spacing: Dp = 16.dp, dotSize: Dp = 1.5.dp): Modifier =
    this.drawWithCache {
        val shader = android.graphics.RuntimeShader(DOT_FIELD_AGSL)
        val brush: Brush = ShaderBrush(shader)
        shader.setFloatUniform("spacing", spacing.toPx())
        shader.setFloatUniform("radius", dotSize.toPx() / 2f)
        shader.setFloatUniform("tint", color.red * color.alpha, color.green * color.alpha, color.blue * color.alpha, color.alpha)
        onDrawBehind { drawRect(brush) }
    }

/** One call site, both paths. */
fun Modifier.dotBackground(color: Color): Modifier =
    if (Build.VERSION.SDK_INT >= 33) dotFieldShader(color) else dotGrid(color)

// ---------------------------------------------------------------- 6. motion: stepped easing, dot-fill

/** Quantises 0..1 into [steps] flat plateaus: animations that tick instead of glide. */
fun stepEasing(steps: Int) = Easing { f -> if (f >= 1f) 1f else floor(f * steps) / steps }

/** Animates the NUMBER of lit dots linearly, so dots light one after another (about [msPerDot] each). */
@Composable
fun animateDotCount(target: Int, msPerDot: Int = 10): Int {
    val v by animateIntAsState(target, tween(durationMillis = (target.coerceAtLeast(1)) * msPerDot, easing = LinearEasing), label = "dots")
    return v
}

// ---------------------------------------------------------------- 7. haptics: primitives with fallback

/** A short rising run of ticks, only where the hardware has real primitives; otherwise returns false so the caller can use HapticFeedbackType. */
fun Vibrator.dotFillBuzz(steps: Int = 6): Boolean {
    if (Build.VERSION.SDK_INT < 31 || !hasVibrator()) return false
    if (!areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)) return false
    val c = VibrationEffect.startComposition()
    for (i in 0 until steps) {
        c.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.25f + 0.6f * i / (steps - 1).coerceAtLeast(1), if (i == 0) 0 else 28)
    }
    vibrate(c.compose())
    return true
}
```

### 3.3 AGSL notes

- `RuntimeShader` is API 33 (docs: "Added in API level 33"); in Compose wrap it in `ShaderBrush` and `drawRect(brush)`. AGSL must return a **premultiplied** colour, hence `tint` is passed premultiplied in the snippet. Set uniforms inside `drawWithCache`/`onDrawBehind`, never per recomposition.
- For a dot-matrix FILTER on existing content (camera/hero image to dots), use `Modifier.graphicsLayer { renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect() }` (API 33). Fallback below 33: skip the effect or pre-render a bitmap. Not needed for the planned UI.
- Rule: one code path (`drawPoints`) unless a measured problem appears.

### 3.4 Dot-matrix type

| Font | Licence | Size | Axes / notes |
|---|---|---|---|
| **Doto** (googlefonts/doto, from oliverlalan/Doto) | SIL OFL | 456,924 B variable; **131,260 B** subset to ASCII; 70,744 B ASCII with roundness pinned (measured) | Axes ROND 0..100 and wght 100..900 (the **default weight is 900**, so always set `FontVariation.weight(...)` explicitly; 400 to 700 reads best). Each glyph on a 6x10 matrix, Latin kernel/core. |
| Space Mono Regular / Bold | OFL | 99,356 / 98,232 B | Mono labels (uppercase, +0.5 sp tracking). Closest free feel to Nothing's Lettera Mono. |
| Space Grotesk (variable) | OFL | 136,676 B | Stand-in for NType 82 if you want a quirky grotesk body. Optional: Inter files already exist in `res/font`. |
| DotGothic16 | OFL | 2.07 MB (CJK) | Too big. Skip. |
| Ndot 57 / NType 82 / Lettera Mono | proprietary | n/a | Nothing's real faces. Do not use or imitate by tracing. |

Doto from Compose (variable axes need API 26+; below that, the default instance renders, so also pin a sensible default by baking weight into the subset):

```kotlin
val Doto = FontFamily(Font(R.font.doto_ascii, variationSettings = FontVariation.Settings(FontVariation.weight(600), FontVariation.Setting("ROND", 100f))))
```

When to use which: Doto `Text` for clock/date/numerals in headers and widgets (selectable, scales with font size, free accessibility). Canvas `DotMatrixText` only when you need per-dot animation (digit scramble, dot-by-dot reveal) or a non-Latin glyph Doto lacks.

### 3.5 Open-source landscape (GitHub search, 2026-12-09)

No reusable library exists. Everything found is a small single-app repo, most with no licence file (so not reusable as is):

| Repo | Stars | Licence | What it is | Reuse? |
|---|---|---|---|---|
| `meetdheeran/morse` | 1 | none stated | Nothing OS 5 style launcher, dot-matrix widgets; uses Doto + Geist (both OFL) | Confirms Doto is the community's choice. No code reuse (no licence). |
| `Nithin0029/Essentialkeyexpense` | 1 | MIT | Expense tracker with Nothing-inspired design | Possible reference for screens; not a library. |
| `amal-infosec/dotboard` | 4 | none | Keyboard in Nothing language | Reference only. |
| `Durhol/NothingAction` | 2 | MIT | Essential Key engine, NDot 57 typography | Not relevant to UI. |
| `ankittale-arch/The-Dot-Matrix` | 0 | none | Dot-matrix digital clock | Same idea as `DotMatrixText`. |
| `SmartToolFactory/Compose-ProgressIndicator` | 62 | none | Generic circle/dot progress indicators, last push 2022-11 | Stale, not dot-matrix. |
| `tommybuonomo/dotsindicator` | (large) | Apache-2.0 | Pager dots | Wrong problem. |
| Dotify article (ProAndroidDev / droidcon, 2025-08) | n/a | n/a | Renders text to a bitmap then converts to a dot grid | Good idea for arbitrary text to dots if Doto is not enough (the page I could open returned 404, so unverified). |
| Nothing Glyph SDK | n/a | n/a | Controls the phone's rear LEDs | Unrelated to on-screen UI. |

Verdict: write the primitives ourselves (about 150 lines, already compiled); reuse only the fonts.

## 4. Theming two style systems

### 4.1 Options

| Option | How | Pros | Cons |
|---|---|---|---|
| A. Two full `MaterialTheme`s | `if (nothing) NothingTheme else PixelTheme` | trivial | Components that Material has no slot for (dotted dividers, hairline borders, dot numerals) still need branching; duplicates setup. |
| B. Tokens only (CompositionLocal) | `LocalStyle` read by every component | total control | Material components (Button, Switch, Slider, TextField) would not change unless you wrap all of them. |
| **C. Hybrid (recommended)** | Swap the Material slots (colours, shapes, motion, typography) AND provide `StyleTokens` for the rest | Material components follow automatically; custom components branch on a few tokens; officially documented patterns | A little discipline: new shared components must read tokens. |

Official guidance (developer.android.com "Custom design systems in Compose"): extend or replace `ColorScheme`/`Typography`/`Shapes`, add your own classes via `staticCompositionLocalOf`, expose an `object XTheme { val colors @Composable get() = LocalX.current }`, and wrap Material components in your own composables to inject non-Material values. Material components apply `ripple()` through `LocalRippleConfiguration` (null disables ripple; M3 1.5.0-beta01 added `LocalRippleThemeConfiguration`). Samples: the Jetsnack sample linked from that page (fully custom `JetsnackTheme`, own components), and Now in Android's `NiaTheme` (extra locals for gradients/tint, not re-fetched).

### 4.2 Strict monochrome + red accent, no dynamic colour (compiled)

Dynamic colour is opt-in: it only happens if you call `dynamicLightColorScheme/dynamicDarkColorScheme`. For the Nothing style simply do not, and build the scheme by hand. The compiled helper sets every container slot so no tinted default leaks through (`surfaceTint = Transparent` kills elevation tint). Red goes on `tertiary` and `error` only; `primary` stays black/white so Material buttons are monochrome and red stays a rare signal. Red value `#D71921` is a **third-party approximation** (madegooddesigns brand write-up, which itself flags it as observed); no official hex was found, so keep it a single constant.

Shapes: M3 1.5.0's `Shapes(...)` constructor has 8 slots (`extraSmall`, `small`, `medium`, `large`, `extraLarge`, `largeIncreased`, `extraLargeIncreased`, `extraExtraLarge`); `full` and `none` only arrive in 1.6.0-alpha02. Set all 8. Buttons, switches and sliders default to fully rounded shapes (the dedicated `Shapes.full` slot only arrives in 1.6.0-alpha02, so in 1.5.0 do not rely on a theme slot), so for squared Nothing buttons pass `shape = ...` explicitly in your wrapper composable. Suggested sets: Pixel keeps 28/22/16/10/6 dp; Nothing 2/4/8/12/16 dp for controls, cards 12 dp, pills only for chips and toggles.

### 4.3 Making shared components switch cheaply

```kotlin
enum class UiStyle { Pixel, Nothing }

@Immutable class StyleTokens(
    val style: UiStyle, val cardShape: Shape, val chipShape: Shape,
    val hairline: Dp, val iconStroke: Float,
    val dottedSeparators: Boolean, val numeralsAreDotMatrix: Boolean,
)
val LocalStyle = staticCompositionLocalOf<StyleTokens> { error("VSyncTheme missing") }
```

(Full compiled version, including `StyledTheme(style, dark, pixelScheme, pixelShapes)`, `nothingScheme(dark)`, `NothingShapes`, `NothingMotion` and `restroked`, is in the second file below.)

Practical steps for this codebase:

1. `VSyncTheme` gets a `style` parameter from `Prefs` and delegates to `StyledTheme`. Typography: pass a Nothing `Typography` (Space Mono labels, Doto for `display*`) the same way.
2. Replace the top-level `CardShape`, `GroupShape`, `TileShape` constants (31 uses) with `LocalStyle.current.cardShape` reads (or `MaterialTheme.shapes.large`). This is the main migration cost.
3. Icons: turn the `Lucide` object into an interface `IconSet` with two implementations (`PixelIcons` = today's Material mappings, `NothingIcons` = Lucide restroked). Provide it with a `staticCompositionLocalOf`, and call sites change from `Lucide.House` to `LocalIcons.current.House` (58 sites; a thin `@Composable fun icons() = LocalIcons.current` keeps diffs small). The current object cannot read a CompositionLocal because its getters are non-composable.
4. Branch inside about 10 shared primitives only (surface/card, divider, progress linear + ring, numeral text, chip, toggle, press feedback). Everything else is Material and follows the scheme.
5. Use `staticCompositionLocalOf`, not `compositionLocalOf`: the style changes rarely and a change should recompose the whole tree anyway.
6. Press feedback: Pixel keeps `pressScale`; Nothing swaps to an instant colour invert (see 5.1) through the same modifier entry point (`softClickable` reads the token).
7. Add a Nothing-specific status palette in `LocalStatus`: keep success/warning as greys plus red for danger to stay strictly monochrome (design decision for you; the compiled scheme assumes it).

## 5. Motion and haptics

### 5.1 Motion specs (design recommendation, not from a spec; tune on device)

Principle: things snap, they do not float. No springs, no overshoot, no scale-bounce. Colour inversions and dot steps carry the feedback.

| Interaction | Duration | Easing | Notes |
|---|---|---|---|
| Press feedback | in 0 to 40 ms, out 60 ms | linear | Invert container/content colours (or add a 1 dp border) instead of scaling. |
| Toggle / checkbox / tab switch | 90 to 120 ms | linear, or `CubicBezierEasing(0.2f, 0f, 0f, 1f)` | Haptic `ToggleOn/Off` at the start of the motion. |
| Page / dialog enter | 180 ms | `CubicBezierEasing(0.2f, 0f, 0f, 1f)` (hard ease-out) | Fade + 8 dp translate, or fade only. No scale. |
| Page / dialog exit | 100 ms | linear | Faster out than in. |
| Dot-fill progress | 6 to 12 ms per dot, whole sweep capped at about 400 ms | **linear on an integer count** (`animateDotCount`) | Dots light one after another; quantisation comes from the integer, not the easing. |
| Indeterminate dot chase | 60 to 80 ms per step | `stepEasing(n)` over `infiniteRepeatable(tween(n * 70, LinearEasing))` | A lit window of 3 to 5 dots moving round the ring. |
| Number change | 3 frames (about 48 ms) of random unlit/lit scramble then settle | stepped | Optional flourish on the dot-matrix clock/percentage. |
| List item reveal | 0 to 20 ms stagger, max 5 items | linear fade | Pixel's 40 ms x 8 stagger is too soft for this style. |
| Reduced motion | honour `ANIMATOR_DURATION_SCALE` | | Compose animation specs already follow the system animator scale; also offer an in-app "Reduce motion" which swaps tweens for `snap()`. |

The compiled `NothingMotion : MotionScheme` returns `tween(180)` spatial default, 120 fast, 260 slow, and linear 100/60/160 ms effects, so Material components (switch, sheet, chips) inherit it through `MaterialExpressiveTheme(motionScheme = ...)`. `MotionScheme` is a public interface in material3 1.5.0 with exactly those 6 generic functions; note that adding members upstream later would break the implementation, so keep it in one file.

### 5.2 Haptics

Facts verified in the official docs and androidx source:

- Compose `HapticFeedbackType` (ui 1.13.1) has `Confirm`, `Reject`, `ToggleOn`, `ToggleOff`, `SegmentTick`, `SegmentFrequentTick`, `GestureThresholdActivate`, `GestureEnd`, `ContextClick`, `VirtualKey`, `KeyboardTap`, `LongPress`, `TextHandleMove` (the first group added in 1.8.0). It maps to `ViewCompat.performHapticFeedback(view, HapticFeedbackConstantsCompat.*)`, which has documented fallbacks: `SEGMENT_TICK` below API 34 plays CONTEXT_CLICK; `SEGMENT_FREQUENT_TICK` and `TOGGLE_OFF` fall back to CLOCK_TICK; `TOGGLE_ON` to CONTEXT_CLICK; `CONFIRM`/`REJECT` below API 30 to VIRTUAL_KEY/LONG_PRESS. No permission needed; honours the user's touch-feedback setting.
- `VibrationEffect.Composition` (API 30+; `PRIMITIVE_LOW_TICK` is API 31) has **no automatic fallback**: if any primitive is unsupported the whole effect does not play, so call `areAllPrimitivesSupported(...)` first (reliable from API 31; API 30 returns true for all). Needs `<uses-permission android:name="android.permission.VIBRATE"/>` (currently absent).
- Android 16 (26Q4) adds `VibrationEffect.Builder` with presets, envelopes and automatic fallback, and supersedes Composition. Optional later; not needed now.
- Docs warn against one-shot/waveform buzzing as feedback ("often too loud"); avoid it as a fallback.

Recommended mapping for the Nothing style (keeps the existing `Ticks` class, just adds methods):

| Event | Call | Notes |
|---|---|---|
| Tap on a button / row | `HapticFeedbackType.VirtualKey` (or `ContextClick`) | crisp, short |
| Dot scrub (dragging a dotted slider/ring) | `SegmentFrequentTick` per dot, rate-limit to at most one per 30 ms | falls back to CLOCK_TICK below API 34 |
| Discrete choice (tab, segment) | `SegmentTick` | existing |
| Toggle | `ToggleOn` / `ToggleOff` | existing |
| Success / error | `Confirm` / `Reject` | existing |
| Pull-to-refresh threshold | `GestureThresholdActivate` | |
| Automatic dot fill (no finger) | none, or one `dotFillBuzz()` at the end | never tick per dot on autonomous animation: it feels like a fault |
| Rich "dot fill" feel on capable phones | `Vibrator.dotFillBuzz(steps = 6)` (LOW_TICK run, 28 ms apart, scale 0.25 to 0.85) | returns false when unsupported so the caller falls back to a single `Confirm` |

Not tested on hardware: LOW_TICK strength and spacing vary by actuator, so these numbers are starting points. Nothing's own phones ship with good linear actuators, which is the likely reference feel.

## 6. Anything else

| Item | Recommendation |
|---|---|
| Dot-grid background | Done: `Modifier.dotGrid` (about 1,500 dots on a phone screen, one call). Opacity 8 to 12 percent; do not put under dense text. |
| Grain / noise | Skip in v1 (Nothing's look is clean). If wanted later: a 64x64 tileable PNG as `ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated))` works on every API; an AGSL noise shader needs API 33. |
| Blur / frosted glass | `Modifier.blur` is API 31+; **Haze** `dev.chrisbanes.haze:haze:2.2.0` (2026-12-02) is the maintained option. Nothing OS 5.0 is described by Nothing as using a frosted layered material, but VSync already removed glass for flat surfaces, so postpone. |
| Widgets | The app uses RemoteViews. Glance `androidx.glance:glance-appwidget:1.2.0` is stable (1.3.0-alpha02 exists) but Glance has no Canvas. For Nothing-style widgets keep RemoteViews and render dot rings/bars into a `Bitmap` with the same `android.graphics.Canvas.drawPoints` helpers (they are plain Android graphics, so they work off-screen). Dotted widget backgrounds can be a tiled-bitmap XML drawable. Doto can be applied through `android:fontFamily` (test variable-font behaviour in RemoteViews on device). |
| Shapes lib | `androidx.graphics:graphics-shapes:1.1.0` (already used) is irrelevant for Nothing's squared language; leave it for Pixel. |
| Accessibility | Dot-matrix is decorative: give every canvas widget `contentDescription` or `progressBarRangeInfo` (the snippets do). Keep unlit dots at 10 to 18 percent so they never carry meaning. Check contrast of 1.5 px strokes and unlit dots in light mode. |

## 7. Final dependency decision

Add (1):

| Dependency | Version | Why |
|---|---|---|
| `com.composables:icons-lucide-cmp` | 2.2.1 | Nothing-style line icons; +16 KB measured in release. |

Add as assets (no Gradle dependency):

| Asset | Size | Source / licence |
|---|---|---|
| `res/font/doto_ascii.ttf` | 131 KB (71 KB if ROND pinned) | Doto, OFL (googlefonts/doto) |
| `res/font/space_mono_regular.ttf` (+ bold if used) | 99 KB each | Space Mono, OFL |
| `res/font/material_symbols_subset.ttf` (only if you want the weight-axis icons) | 18 to 97 KB | Material Symbols, Apache-2.0 |

Hand-write (all compiled already, see the two files below): dot ring / bar / segment bar / divider / grid / matrix numerals, `restroked`, `NothingMotion`, `nothingScheme`, `NothingShapes`, `StyleTokens`/`LocalStyle`, `IconSet` interface (new), `Ticks` additions.

Do not add: Phosphor KMP libs, cortenaui (GPL-3.0), Remix, Iconoir/Solar wrappers, Haze, Glance, any dot-matrix or Nothing-themed library (none is maintained or licensed for reuse).

Manifest: add `VIBRATE` only if you ship the `dotFillBuzz` composition.

## 8. Verification log

| Claim | How verified |
|---|---|
| Maven coordinates, versions, dates | `maven-metadata.xml` and directory listings on repo1.maven.org / dl.google.com (2026-12-09). |
| Lucide cmp has per-icon getters, strokes as `strokeLineWidth = 2f`, 39/40 facade names exist | Downloaded `icons-lucide-cmp-android-2.2.1-sources.jar`, inspected `house.kt`, matched names. |
| Lucide android XML has fixed `android:strokeWidth="2.0"`, 1,665 drawables | Unzipped `icons-lucide-android-2.2.1.aar`. |
| R8 effect (+16,384 B) | Two `assembleRelease` builds in a scratch copy of the project (baseline vs dependency + 39 icons through `restroked`). |
| All Kotlin snippets compile | `:app:compileDebugKotlin` in the scratch copy against the project's real dependency set. Not run on a device. |
| Font subset sizes | fontTools 4.68 `subset` + `varLib.instancer` on the official Material Symbols and Doto TTFs. Rendering in Compose not visually checked. |
| Haptic fallbacks | androidx `HapticFeedbackConstantsCompat.java` and `PlatformHapticFeedback.android.kt` source; Android haptics docs. |
| Nothing typefaces proprietary; red accent approximate | Third-party brand write-ups only; no official Nothing source found. Treat as unverified. |
| Not verified | Frame-time benchmarks; Iconoir/Tabler R8 size; visual match to Nothing OS; Phosphor tree-shaking; Dotify article (404). |

Sources: composablehorizons/compose-icons (github), repo1.maven.org listings for `com/composables`, `io/github/hlcaptain`, `com/adamglin`, `io/github/cortenaui`, `io/github/dev778g-me`, `dev/chrisbanes/haze`; github.com/HLCaptain/symbols; github.com/googlefonts/doto; github.com/google/material-design-icons (variablefont); github.com/lucide-icons/lucide, phosphor-icons/core, tabler/tabler-icons, iconoir-icons/iconoir, Remix-Design/RemixIcon; developer.android.com: custom design systems, MotionScheme, Shapes, HapticFeedbackType, haptics-apis, haptic-feedback, AGSL (using-agsl, brush); androidx source (PlatformHapticFeedback, HapticFeedbackConstantsCompat); madegooddesigns.com Nothing brand guidelines; meetdheeran/morse.

## 9. Compiled support code (theme, icons, tokens, motion)

File: `ui/nothing/NothingKit.kt`

```kotlin
package com.minimallabs.vsync.ui.nothing

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.VectorNode

// ------------------------------------------------ icons: re-stroke any stroke-based ImageVector (Lucide etc.)

/** Copy of a line icon with a new stroke width (and optionally a square/butt cap for a harder, more technical look). */
fun ImageVector.restroked(width: Float = 1.5f, cap: StrokeCap? = null, join: StrokeJoin? = null): ImageVector {
    val b = ImageVector.Builder(
        name = name, defaultWidth = defaultWidth, defaultHeight = defaultHeight,
        viewportWidth = viewportWidth, viewportHeight = viewportHeight,
        tintColor = tintColor, tintBlendMode = tintBlendMode, autoMirror = autoMirror,
    )
    fun copy(node: VectorNode) {
        when (node) {
            is VectorPath -> b.addPath(
                pathData = node.pathData, pathFillType = node.pathFillType, name = node.name,
                fill = node.fill, fillAlpha = node.fillAlpha,
                stroke = node.stroke, strokeAlpha = node.strokeAlpha,
                strokeLineWidth = if (node.stroke != null) width else node.strokeLineWidth,
                strokeLineCap = cap ?: node.strokeLineCap, strokeLineJoin = join ?: node.strokeLineJoin,
                strokeLineMiter = node.strokeLineMiter,
                trimPathStart = node.trimPathStart, trimPathEnd = node.trimPathEnd, trimPathOffset = node.trimPathOffset,
            )
            is VectorGroup -> {
                b.addGroup(node.name, node.rotation, node.pivotX, node.pivotY, node.scaleX, node.scaleY,
                    node.translationX, node.translationY, node.clipPathData)
                node.forEach(::copy)
                b.clearGroup()
            }
        }
    }
    root.forEach(::copy)
    return b.build()
}

// ------------------------------------------------ Material Symbols as a (subset) variable font

/** Draws a Material Symbols glyph by code point at a given weight (100..400 in the subset) and FILL (0/1). */
@Composable
fun SymbolGlyph(
    codePoint: Int, fontRes: Int, description: String?,
    modifier: Modifier = Modifier, weight: Int = 200, fill: Float = 0f, size: Dp = 24.dp, color: Color = Color.Unspecified,
) {
    val family = remember(fontRes, weight, fill) {
        FontFamily(Font(fontRes, variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.Setting("FILL", fill))))
    }
    Text(
        String(Character.toChars(codePoint)),
        modifier.semantics { if (description != null) contentDescription = description },
        color = color,
        style = TextStyle(fontFamily = family, fontSize = (size.value).sp),
    )
}

// ------------------------------------------------ two styles, one tree

enum class UiStyle { Pixel, Nothing }

@Immutable
class StyleTokens(
    val style: UiStyle,
    val cardShape: Shape,
    val chipShape: Shape,
    val hairline: Dp,               // border width instead of tonal elevation
    val iconStroke: Float,          // for ImageVector.restroked
    val dottedSeparators: Boolean,
    val numeralsAreDotMatrix: Boolean,
)

val LocalStyle = staticCompositionLocalOf<StyleTokens> { error("VSyncTheme missing") }

val PixelTokens = StyleTokens(UiStyle.Pixel, RoundedCornerShape(28.dp), RoundedCornerShape(10.dp), 0.dp, 2f, false, false)
val NothingTokens = StyleTokens(UiStyle.Nothing, RoundedCornerShape(12.dp), RoundedCornerShape(2.dp), 1.dp, 1.5f, true, true)

private val NRed = Color(0xFFD71921)

fun nothingScheme(dark: Boolean): ColorScheme = if (dark) darkColorScheme(
    primary = Color(0xFFFFFFFF), onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF1C1C1E), onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFB5B5B8), onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF1C1C1E), onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = NRed, onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF3A0D10), onTertiaryContainer = Color(0xFFFFDAD9),
    error = NRed, onError = Color(0xFFFFFFFF),
    background = Color(0xFF000000), onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF000000), onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF141416), onSurfaceVariant = Color(0xFF9B9BA0),
    surfaceContainerLowest = Color(0xFF000000), surfaceContainerLow = Color(0xFF0B0B0C),
    surfaceContainer = Color(0xFF111112), surfaceContainerHigh = Color(0xFF1A1A1C), surfaceContainerHighest = Color(0xFF232326),
    outline = Color(0xFF5A5A5F), outlineVariant = Color(0xFF2A2A2D),
    surfaceTint = Color.Transparent,
) else lightColorScheme(
    primary = Color(0xFF000000), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEDEDED), onPrimaryContainer = Color(0xFF000000),
    secondary = Color(0xFF5A5A5F), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEDEDED), onSecondaryContainer = Color(0xFF000000),
    tertiary = NRed, onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDAD9), onTertiaryContainer = Color(0xFF410004),
    error = NRed, onError = Color(0xFFFFFFFF),
    background = Color(0xFFF2F2F2), onBackground = Color(0xFF000000),
    surface = Color(0xFFF2F2F2), onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFE6E6E6), onSurfaceVariant = Color(0xFF5A5A5F),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFFFFFFF), surfaceContainerHigh = Color(0xFFEDEDED), surfaceContainerHighest = Color(0xFFE2E2E2),
    outline = Color(0xFF8A8A8E), outlineVariant = Color(0xFFD0D0D2),
    surfaceTint = Color.Transparent,
)

private val NothingShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp), small = RoundedCornerShape(4.dp), medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp), extraLarge = RoundedCornerShape(16.dp),
    largeIncreased = RoundedCornerShape(12.dp), extraLargeIncreased = RoundedCornerShape(16.dp), extraExtraLarge = RoundedCornerShape(20.dp),
)

/** Mechanical motion for every Material component: short, no overshoot, no springs. */
private object NothingMotion : MotionScheme {
    private val out = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = tween(180, easing = out)
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = tween(120, easing = out)
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = tween(260, easing = out)
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = tween(100, easing = androidx.compose.animation.core.LinearEasing)
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = tween(60, easing = androidx.compose.animation.core.LinearEasing)
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = tween(160, easing = androidx.compose.animation.core.LinearEasing)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StyledTheme(style: UiStyle, dark: Boolean, pixelScheme: ColorScheme, pixelShapes: Shapes, content: @Composable () -> Unit) {
    val nothing = style == UiStyle.Nothing
    CompositionLocalProvider(
        LocalStyle provides (if (nothing) NothingTokens else PixelTokens),
        LocalRippleConfiguration provides (if (nothing) null else LocalRippleConfiguration.current),   // null = no ripple
    ) {
        MaterialExpressiveTheme(
            colorScheme = if (nothing) nothingScheme(dark) else pixelScheme,    // never dynamic: it is built, not read from the wallpaper
            shapes = if (nothing) NothingShapes else pixelShapes,
            motionScheme = if (nothing) NothingMotion else MotionScheme.expressive(),
            content = content,
        )
    }
}
```
