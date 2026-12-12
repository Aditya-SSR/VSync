package com.minimallabs.vsync.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import com.minimallabs.vsync.core.Failures
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// ---------------------------------------------------------------- navigation

class NavEntry(val id: Int, val content: @Composable () -> Unit)

/** A small page stack above the tab shell. */
@Stable
class Nav {
    val stack = mutableStateListOf<NavEntry>()
    private var next = 1
    fun push(content: @Composable () -> Unit) { stack.add(NavEntry(next++, content)) }
    fun pop() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    fun popToRoot() { stack.clear() }
}

val LocalNav = staticCompositionLocalOf<Nav> { error("no nav") }

/** Shows the top page with a shared-axis slide; earlier pages keep their state. */
@Composable
fun NavHostLayer(nav: Nav) {
    BackHandler(enabled = nav.stack.isNotEmpty()) { nav.pop() }
    val holder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    val top = nav.stack.lastOrNull()
    AnimatedContent(
        targetState = top,
        transitionSpec = {
            val forward = (targetState?.id ?: 0) > (initialState?.id ?: 0)
            if (forward) (slideInHorizontally(spring(0.9f, 700f)) { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 6 } + fadeOut())
            else (slideInHorizontally(spring(0.9f, 700f)) { -it / 6 } + fadeIn()) togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
        },
        label = "nav",
    ) { entry ->
        if (entry != null) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).pointerInput(Unit) { detectTapGestures { } }) {
                GlassRoot { holder.SaveableStateProvider(entry.id) { entry.content() } }
            }
        }
    }
}

// ---------------------------------------------------------------- page scaffolds

/**
 * A page: a tonal back button, then a big title, then the content. Pass an empty [title] for a
 * page that draws its own top (Home, Timetable).
 */
@Composable
fun Page(
    title: String,
    actions: @Composable RowScope.() -> Unit = {},
    scroll: Boolean = true,
    padding: Dp = 20.dp,
    back: Boolean = true,
    subtitle: String? = null,
    titleStyle: androidx.compose.ui.text.TextStyle? = null,
    onRefresh: (() -> Unit)? = null,
    refreshing: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val nav = LocalNav.current
    val dot = com.minimallabs.vsync.core.App.prefs.uiStyle == "dot"
    val dc = com.minimallabs.vsync.ui.dot.LocalDot.current
    // Pull down to refresh (when the page offers it): a morphing shape follows the finger.
    val pull: @Composable (@Composable () -> Unit) -> Unit = { body ->
        if (onRefresh != null && scroll) PullRefresh(refreshing, onRefresh) { body() } else body()
    }
    pull {
    Column(
        Modifier.fillMaxSize().statusBarsPadding()
            .let { if (scroll) it.verticalScroll(rememberScrollState()) else it }
            .padding(horizontal = padding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        if (title.isNotEmpty() || back) {
            // The back button and the title share one row: no wasted band at the top.
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (back) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape)
                            .background(if (dot) dc.surface else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .let { if (dot) it.border(1.dp, dc.outline, CircleShape) else it }
                            .clickable { nav.pop() },
                        contentAlignment = Alignment.Center,
                    ) { Icon(if (dot) com.minimallabs.vsync.ui.dot.DotIcons.Back else Lucide.ArrowLeft, "Back", Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurface) }
                    Spacer(Modifier.width(14.dp))
                }
                // Dot: the four tab roots wear the dot-matrix title; pages with a back arrow use the clean sans, so the dots stay a signature.
                val dotTitle = if (back) com.minimallabs.vsync.ui.dot.DotType.cardTitle.copy(fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.4).sp)
                    else com.minimallabs.vsync.ui.dot.DotType.title.copy(fontSize = 28.sp, lineHeight = 32.sp)
                Text(
                    if (dot && !back) title.uppercase() else title,
                    style = titleStyle ?: if (dot) dotTitle else MaterialTheme.typography.headlineLarge,
                    maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                actions()
            }
        }
        if (subtitle != null) {
            if (dot) com.minimallabs.vsync.ui.dot.MonoLabel(subtitle, Modifier.padding(start = 2.dp), style = com.minimallabs.vsync.ui.dot.DotType.labelSmall)
            else Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = LocalTones.current.secondaryLabel, modifier = Modifier.offset(y = (-8).dp))
        }
        content()
        if (scroll) Spacer(Modifier.height(130.dp))
    }
    }
}

/**
 * Pull to refresh with Pixel's own indicator: a loading shape that morphs as you pull and keeps
 * spinning while [refreshing]. Wraps a scrolling page.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PullRefresh(refreshing: Boolean, onRefresh: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val state = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
    val ticks = rememberTicks()
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { ticks.confirm(); com.minimallabs.vsync.core.Connectivity.nudge(); onRefresh() },
        modifier = modifier.fillMaxSize(),
        state = state,
        indicator = {
            if (com.minimallabs.vsync.core.App.prefs.uiStyle == "dot") {
                com.minimallabs.vsync.ui.dot.DotPullIndicator(
                    state.distanceFraction, refreshing,
                    Modifier.align(Alignment.TopCenter).statusBarsPadding(),
                )
            } else androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.LoadingIndicator(
                state = state, isRefreshing = refreshing,
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding(),
            )
        },
    ) {
        // The page follows the finger down (and rests there while refreshing) so the shape never covers it.
        val settle by animateFloatAsState(if (refreshing) 1f else 0f, spring(0.8f, 400f), label = "pullSettle")
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val pulled = if (refreshing) 0f else state.distanceFraction.coerceIn(0f, 1.2f)
                translationY = maxOf(settle, pulled) * 56.dp.toPx()
            },
        ) { content() }
    }
}

/** A tab's root: same page, no back arrow. */
@Composable
fun TabScreen(title: String, subtitle: String? = null, actions: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) =
    Page(title, actions = actions, back = false, subtitle = subtitle, content = content)

// ---------------------------------------------------------------- surfaces

/** The standard card: a tonal container, radius 28. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(20.dp),
    @Suppress("UNUSED_PARAMETER") bordered: Boolean = false,
    container: Color = MaterialTheme.colorScheme.surfaceContainer,
    shape: Shape = CardShape,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxWidth().clip(shape).background(container)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(padding),
        content = content,
    )
}

/** Corners for row [i] of [count] in a Pixel Settings-style list: big outside, small between. */
fun segmentShape(i: Int, count: Int): Shape {
    val big = CardRadius
    val small = InnerRadius
    return when {
        count <= 1 -> RoundedCornerShape(big)
        i == 0 -> RoundedCornerShape(big, big, small, small)
        i == count - 1 -> RoundedCornerShape(small, small, big, big)
        else -> RoundedCornerShape(small)
    }
}

/** A grouped list: one tonal tile per row, big corners at the ends and small ones between. */
class GroupScope {
    internal val rows = ArrayList<@Composable () -> Unit>()
    fun row(content: @Composable () -> Unit) { rows.add(content) }
}

@Composable
fun Group(header: String? = null, footer: String? = null, build: GroupScope.() -> Unit) {
    val scope = GroupScope().apply(build)
    if (scope.rows.isEmpty()) return
    Column {
        if (header != null) Text(
            header, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, bottom = 8.dp, top = 6.dp),
        )
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val count = scope.rows.size
            scope.rows.forEachIndexed { i, r ->
                Box(Modifier.fillMaxWidth().clip(segmentShape(i, count)).background(MaterialTheme.colorScheme.surfaceContainer)) { r() }
            }
        }
        if (footer != null) Detail(footer, Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp))
    }
}

/** A list row: an icon bubble, the title, optional detail, then a value, switch or chevron. */
@Composable
fun ListRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    value: String? = null,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    chevron: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val click: (() -> Unit)? = onClick ?: if (checked != null && onCheckedChange != null) ({ onCheckedChange(!checked) }) else null
    val scheme = MaterialTheme.colorScheme
    val special = titleColor != scheme.onSurface
    Row(
        Modifier.fillMaxWidth().let { if (click != null) it.clickable(onClick = click) else it }
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(if (special) titleColor.copy(alpha = 0.14f) else scheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, Modifier.size(22.dp), tint = if (special) titleColor else scheme.onSecondaryContainer) }
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp), color = titleColor)
            if (!subtitle.isNullOrBlank()) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = LocalTones.current.secondaryLabel, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        if (value != null) {
            Spacer(Modifier.width(8.dp))
            Text(value, style = MaterialTheme.typography.bodyMedium, color = LocalTones.current.secondaryLabel, maxLines = 1)
        }
        if (checked != null) {
            Spacer(Modifier.width(12.dp))
            IosSwitch(checked) { onCheckedChange?.invoke(it) }
        } else if (onClick != null && chevron) {
            Spacer(Modifier.width(4.dp))
            Icon(Lucide.ChevronRight, null, Modifier.size(22.dp), tint = LocalTones.current.tertiaryLabel)
        }
    }
}

/** Kept for older call sites; same as [ListRow]. */
@Composable
fun SettingRow(
    title: String, subtitle: String? = null, icon: ImageVector? = null, checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null, titleColor: Color = MaterialTheme.colorScheme.onSurface, onClick: (() -> Unit)? = null,
) = ListRow(title, subtitle, icon, null, checked, onCheckedChange, titleColor, true, onClick)

/** Material's switch with the Pixel check in the thumb (the name is from the iOS look it replaced). */
@Composable
fun IosSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked, onCheckedChange = onChange,
        thumbContent = if (checked) ({ Icon(Icons.Rounded.Check, null, Modifier.size(SwitchDefaults.IconSize)) }) else null,
    )
}

/** A connected pill control: a tonal track with the selection sliding under the label. */
@Composable
fun Segmented(labels: List<String>, selected: Int, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleMedium, onSelect: (Int) -> Unit) {
    // In the Dot style every switcher (meals, Theory/Lab, exam types, theme mode...) is the Dot segmented pill.
    if (com.minimallabs.vsync.core.App.prefs.uiStyle == "dot") {
        com.minimallabs.vsync.ui.dot.DotSegmented(labels, selected, onSelect = onSelect)
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(5.dp)) {
        val w = maxWidth / labels.size
        val x by animateDpAsState(w * selected, spring(dampingRatio = 0.92f, stiffness = 560f), label = "seg")
        Box(Modifier.offset(x = x).width(w).fillMaxHeight().clip(CircleShape).background(MaterialTheme.colorScheme.primary))
        Row(Modifier.fillMaxSize()) {
            labels.forEachIndexed { i, label ->
                val tint by animateColorAsState(
                    if (i == selected) MaterialTheme.colorScheme.onPrimary else LocalTones.current.secondaryLabel, label = "segTint",
                )
                Box(
                    Modifier.weight(1f).fillMaxHeight()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) { Text(label, style = style, maxLines = 1, softWrap = false, color = tint) }
            }
        }
    }
}

/** Filled button; it squares up when pressed (Material 3 Expressive). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, busy: Boolean = false, onClick: () -> Unit) {
    androidx.compose.material3.Button(
        onClick = onClick, enabled = enabled && !busy, modifier = modifier.height(56.dp),
        shapes = ButtonDefaults.shapes(),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        if (busy) LoadingIndicator(Modifier.size(28.dp), color = MaterialTheme.colorScheme.onPrimary)
        else Text(text, style = MaterialTheme.typography.titleMedium, maxLines = 1, softWrap = false)
    }
}

/** Quiet button: a tonal pill. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    androidx.compose.material3.FilledTonalButton(
        onClick = onClick, enabled = enabled, modifier = modifier.height(56.dp),
        shapes = ButtonDefaults.shapes(),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) { Text(text, style = MaterialTheme.typography.titleMedium, maxLines = 1, softWrap = false) }
}

/** A text action ("Manage", "Add") in the accent colour. */
@Composable
fun TextAction(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary, enabled: Boolean = true, onClick: () -> Unit) {
    Text(
        text, style = MaterialTheme.typography.titleMedium.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize),
        color = color.copy(alpha = if (enabled) 1f else 0.4f),
        modifier = modifier.clip(CircleShape).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

/** A round tonal icon button for the title row. */
@Composable
fun BarButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurface) }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BarSpinner() {
    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { LoadingIndicator(Modifier.size(34.dp)) }
}

// ---------------------------------------------------------------- text

/** A section heading, with an optional action on the right. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

/** Small secondary text. */
@Composable
fun Detail(text: String, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE, color: Color = LocalTones.current.secondaryLabel, center: Boolean = false) {
    Text(
        text, style = MaterialTheme.typography.bodyMedium, color = color, modifier = modifier, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        textAlign = if (center) androidx.compose.ui.text.style.TextAlign.Center else null,
    )
}

@Composable
fun Muted(text: String, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) = Detail(text, modifier, maxLines)

/**
 * A small tonal tag ("THEORY", "NOW"). Without a [container] it tints a soft fill from [color];
 * with one it is a solid chip.
 */
@Composable
fun Pill(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    container: Color = Color.Transparent,
    modifier: Modifier = Modifier,
) {
    Text(
        text, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
        color = color, maxLines = 1,
        modifier = modifier.clip(CircleShape)
            .background(if (container == Color.Transparent) color.copy(alpha = 0.13f) else container)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
fun StatusPill(text: String, color: Color) = Pill(text, color = color)

@Composable
fun KeyValue(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = LocalTones.current.secondaryLabel, modifier = Modifier.padding(end = 12.dp))
        Text(value.ifBlank { "-" }, style = MaterialTheme.typography.bodyLarge, color = valueColor, textAlign = TextAlign.End, modifier = Modifier.weight(1f, fill = false))
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(LocalTones.current.separator.copy(alpha = 0.6f)))
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CenterLoader(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { LoadingIndicator(Modifier.size(56.dp)) }
}

@Composable
fun EmptyState(title: String, message: String? = null, action: String? = null, icon: ImageVector = Icons.Rounded.AutoAwesome, onAction: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(vertical = 44.dp, horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BreathingBlob(Blob.Cookie, Blob.Sunny, size = 92.dp, container = MaterialTheme.colorScheme.secondaryContainer) {
            Icon(icon, null, Modifier.size(34.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        if (message != null) {
            Spacer(Modifier.height(6.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = LocalTones.current.secondaryLabel, textAlign = TextAlign.Center)
        }
        if (action != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            SecondaryButton(action, onClick = onAction)
        }
    }
}

@Composable
fun ErrorLine(message: String) = ErrorNotice(message)

/** A horizontally scrolling row of choice chips. */
@Composable
fun ChipRow(options: List<String>, selected: String?, label: (String) -> String = { it }, onPick: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (o in options) {
            val on = o == selected
            Text(
                label(o), style = MaterialTheme.typography.labelLarge, maxLines = 1,
                color = if (on) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(14.dp))
                    .background(if (on) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { onPick(o) }.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}

// ---------------------------------------------------------------- async state

sealed interface Load<out T> {
    data object Idle : Load<Nothing>
    data object Loading : Load<Nothing>
    data class Data<T>(val value: T) : Load<T>
    data class Error(val message: String) : Load<Nothing>
}

/** Runs one request at a time and exposes it to Compose; keeps the last good value on screen. */
@Stable
class Loader<T>(private val scope: CoroutineScope, initial: T? = null) {
    var state by mutableStateOf<Load<T>>(if (initial != null) Load.Data(initial) else Load.Idle)
        private set
    var value by mutableStateOf(initial)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    val loading: Boolean get() = state is Load.Loading
    private var job: Job? = null

    fun set(v: T) { value = v; state = Load.Data(v); error = null }

    fun run(fallback: String = "An unexpected error occurred. Please try again.", onDone: (T) -> Unit = {}, block: suspend () -> T) {
        job?.cancel()
        state = Load.Loading
        error = null
        job = scope.launch {
            try {
                val v = block()
                value = v
                state = Load.Data(v)
                onDone(v)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                val msg = Failures.messageFor(e, fallback)
                error = msg
                state = Load.Error(msg)
            }
        }
    }
}

@Composable
fun <T> rememberLoader(initial: T? = null): Loader<T> {
    val scope = rememberCoroutineScope()
    return remember { Loader(scope, initial) }
}
