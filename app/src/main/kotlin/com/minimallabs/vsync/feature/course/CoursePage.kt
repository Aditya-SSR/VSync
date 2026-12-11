package com.minimallabs.vsync.feature.course

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.core.DemoMode
import com.minimallabs.vsync.core.Files
import com.minimallabs.vsync.data.AppJson
import com.minimallabs.vsync.data.CourseClassEntry
import com.minimallabs.vsync.data.CourseOption
import com.minimallabs.vsync.data.CoursePageDetail
import com.minimallabs.vsync.data.CoursesResponse
import com.minimallabs.vsync.data.SlotsResponse
import com.minimallabs.vsync.ui.AppCard
import com.minimallabs.vsync.ui.Blob
import com.minimallabs.vsync.ui.BlobCycle
import com.minimallabs.vsync.ui.BreathingBlob
import com.minimallabs.vsync.ui.CardShape
import com.minimallabs.vsync.ui.CenterLoader
import com.minimallabs.vsync.ui.Detail
import com.minimallabs.vsync.ui.EmptyState
import com.minimallabs.vsync.ui.LocalNav
import com.minimallabs.vsync.ui.LocalTones
import com.minimallabs.vsync.ui.Lucide
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.Pill
import com.minimallabs.vsync.ui.SectionTitle
import com.minimallabs.vsync.ui.ShapeTile
import com.minimallabs.vsync.ui.rememberLoader
import com.minimallabs.vsync.ui.segmentShape
import com.minimallabs.vsync.ui.softClickable
import com.minimallabs.vsync.ui.staggerIn
import kotlinx.coroutines.launch

private fun typeLabel(type: String) = when (type.uppercase()) {
    "ETH" -> "Embedded Theory"
    "ELA" -> "Embedded Lab"
    "TH" -> "Theory"
    "LO" -> "Lab Only"
    "PJT" -> "Project"
    "SS" -> "Soft Skill"
    else -> type
}

/** A container and the colour for text on it; rotated by position so neighbours differ. */
@Composable
private fun toneAt(i: Int): Pair<Color, Color> {
    val s = MaterialTheme.colorScheme
    return when (i % 3) {
        0 -> s.secondaryContainer to s.onSecondaryContainer
        1 -> s.tertiaryContainer to s.onTertiaryContainer
        else -> s.surfaceContainerHigh to s.onSurface
    }
}

/** Course picker -> class entries (slots) -> lectures and material. All live from VTOP. */
@Composable
fun CoursePage() {
    val nav = LocalNav.current
    val loader = rememberLoader<CoursesResponse>()
    fun load() = loader.run {
        if (DemoMode.isOn) DemoMode.section("courses")
        else { val sem = App.semesterId; AppJson.decodeFromString(App.vtop { it.text("courses_for_course_page", sem) }) }
    }
    LaunchedEffect(Unit) { load() }
    if (App.prefs.uiStyle == "dot") {
        DotCoursePage(loader.value?.courses, loader.error, loader.loading, { load() }) { c -> nav.push { SlotsPage(c) } }
        return
    }
    // Pull down to refresh; no button.
    Page("Course Page", onRefresh = { load() }, refreshing = loader.loading) {
        val courses = loader.value?.courses
        when {
            courses == null && loader.error != null -> EmptyState("Couldn't load courses", loader.error, "Retry") { load() }
            courses == null -> CenterLoader()
            courses.isEmpty() -> EmptyState("No courses found", "VTOP lists no courses for this semester.")
            else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                courses.forEachIndexed { i, c ->
                    Box(Modifier.staggerIn(i, "course-${c.value}")) { CourseCard(c, i) { nav.push { SlotsPage(c) } } }
                }
            }
        }
    }
}

/** A course: a blob tile, the name over two lines, then code and type as chips. */
@Composable
private fun CourseCard(c: CourseOption, index: Int, onClick: () -> Unit) {
    val (bg, on) = toneAt(index)
    Row(
        Modifier.fillMaxWidth().softClickable(onClick).clip(CardShape).background(bg).padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShapeTile(BlobCycle[index % BlobCycle.size], size = 56.dp, container = on.copy(alpha = 0.14f)) {
            Icon(Lucide.BookText, null, Modifier.size(26.dp), tint = on)
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(c.courseTitle, style = MaterialTheme.typography.titleMedium, color = on, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (c.courseCode.isNotBlank()) Pill(c.courseCode, color = on)
                Pill(typeLabel(c.courseType).uppercase(), color = on.copy(alpha = 0.85f))
            }
        }
    }
}

@Composable
private fun SlotsPage(course: CourseOption) {
    val nav = LocalNav.current
    val loader = rememberLoader<SlotsResponse>()
    fun load() = loader.run {
        if (DemoMode.isOn) DemoMode.section("slots")
        else { val sem = App.semesterId; AppJson.decodeFromString(App.vtop { it.text("slots_for_course_page", sem, course.value) }) }
    }
    LaunchedEffect(course.value) { load() }
    if (App.prefs.uiStyle == "dot") {
        DotSlotsPage(course, loader.value, loader.error, loader.loading, { load() }) { e -> nav.push { LecturesPage(e) } }
        return
    }
    Page(course.courseCode.ifBlank { "Classes" }, onRefresh = { load() }, refreshing = loader.loading) {
        val s = MaterialTheme.colorScheme
        // The course itself, as a header card.
        AppCard(container = s.primaryContainer) {
            Text(course.courseTitle, style = MaterialTheme.typography.titleLarge, color = s.onPrimaryContainer)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (course.courseCode.isNotBlank()) Pill(course.courseCode, color = s.onPrimaryContainer)
                Pill(typeLabel(course.courseType).uppercase(), color = s.onPrimaryContainer)
            }
        }
        val entries = loader.value?.classEntries
        when {
            entries == null && loader.error != null -> EmptyState("Couldn't load classes", loader.error, "Retry") { load() }
            entries == null -> CenterLoader()
            entries.isEmpty() -> EmptyState("No classes found", "No faculty or slots are listed for this course.")
            else -> {
                Text("Pick a faculty and slot", style = MaterialTheme.typography.titleSmall, color = s.primary, modifier = Modifier.padding(start = 6.dp, top = 4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    entries.forEachIndexed { i, e ->
                        Box(Modifier.staggerIn(i, "slot-${e.classId}")) { ClassEntryRow(e, i, entries.size) { nav.push { LecturesPage(e) } } }
                    }
                }
            }
        }
    }
}

/** One faculty and slot, in a Pixel Settings style list: big corners at the ends, small between. */
@Composable
private fun ClassEntryRow(e: CourseClassEntry, index: Int, count: Int, onClick: () -> Unit) {
    val s = MaterialTheme.colorScheme
    val (tile, onTile) = toneAt(index)
    Row(
        Modifier.fillMaxWidth().clip(segmentShape(index, count)).background(s.surfaceContainer)
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShapeTile(BlobCycle[(index + 3) % BlobCycle.size], size = 46.dp, container = tile) {
            Text(e.faculty.trim().firstOrNull()?.uppercase() ?: "?", style = MaterialTheme.typography.titleMedium, color = onTile)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(e.faculty.ifBlank { "Faculty" }, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Detail("${typeLabel(e.courseType)} · ${e.slot}")
            if (e.classGroup.isNotBlank()) Detail(e.classGroup)
        }
        Icon(Lucide.ChevronRight, null, Modifier.size(22.dp), tint = LocalTones.current.tertiaryLabel)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LecturesPage(entry: CourseClassEntry) {
    val scope = rememberCoroutineScope()
    val loader = rememberLoader<CoursePageDetail>()
    var busy by remember { mutableStateOf<String?>(null) }
    fun load() = loader.run {
        if (DemoMode.isOn) DemoMode.section("course_detail")
        else { val sem = App.semesterId; AppJson.decodeFromString(App.vtop { it.text("course_detail", sem, entry.erpId, entry.classId) }) }
    }
    LaunchedEffect(entry.classId) { load() }

    fun download(key: String, name: String, label: String, extension: String? = null, fetch: suspend () -> ByteArray) {
        if (busy != null) return
        busy = key
        scope.launch {
            Files.fetchSaveOpen(name, label, extension, fetch)
            busy = null
        }
    }

    if (App.prefs.uiStyle == "dot") {
        val dotCode = (loader.value?.courseInfo?.courseCode ?: "").ifBlank { entry.courseCode }
        DotLecturesPage(
            entry, loader.value, loader.error, loader.loading, busy, { load() },
            onAll = { path -> download("all", "${dotCode}_all_materials", "Course Materials (ZIP)", "zip") { App.vtop { it.bytes("download_all_course_materials", path) } } },
            onSyllabus = { path -> download("syllabus", "${dotCode}_syllabus", "Course Syllabus") { App.vtop { it.bytes("download_course_material", path) } } },
            onMaterial = { m -> download(m.downloadPath, "${dotCode}_${m.label.ifBlank { "material" }}", "Course Material") { App.vtop { it.bytes("download_course_material", m.downloadPath) } } },
        )
        return
    }
    Page(entry.courseCode.ifBlank { "Lectures" }, onRefresh = { load() }, refreshing = loader.loading) {
        val d = loader.value
        when {
            d == null && loader.error != null -> { EmptyState("Couldn't load the course page", loader.error, "Retry") { load() }; return@Page }
            d == null -> { CenterLoader(); return@Page }
        }
        val info = d!!.courseInfo
        val code = info.courseCode.ifBlank { entry.courseCode }
        val s = MaterialTheme.colorScheme
        // Header: who teaches it, when, and the bulk downloads as tonal chips.
        AppCard(container = s.primaryContainer) {
            Text(info.courseTitle.ifBlank { entry.courseTitle }, style = MaterialTheme.typography.titleLarge, color = s.onPrimaryContainer)
            Spacer(Modifier.height(4.dp))
            Text(info.faculty.ifBlank { entry.faculty }, style = MaterialTheme.typography.bodyLarge, color = s.onPrimaryContainer.copy(alpha = 0.85f))
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val slot = info.slot.ifBlank { entry.slot }
                if (slot.isNotBlank()) Pill(slot, color = s.onPrimaryContainer)
                Pill(typeLabel(info.courseType).uppercase(), color = s.onPrimaryContainer)
            }
            val all = d.downloadAllPath?.takeIf { it.isNotBlank() }
            // The parsed syllabus path is used directly: rebuilding it from the
            // course type fails when VTOP gives the long name.
            val syllabus = d.syllabusDownloadPath?.takeIf { it.isNotBlank() }
            if (all != null || syllabus != null) {
                Spacer(Modifier.height(14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (all != null) DownloadChip("All materials", Icons.Rounded.FolderZip, busy == "all", busy == null) {
                        download("all", "${code}_all_materials", "Course Materials (ZIP)", "zip") { App.vtop { it.bytes("download_all_course_materials", all) } }
                    }
                    if (syllabus != null) DownloadChip("Syllabus", Icons.Rounded.Description, busy == "syllabus", busy == null) {
                        download("syllabus", "${code}_syllabus", "Course Syllabus") { App.vtop { it.bytes("download_course_material", syllabus) } }
                    }
                }
            }
        }
        SectionTitle("Lectures")
        if (d.lectures.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                BreathingBlob(Blob.Cookie6, Blob.Pill, size = 72.dp, container = s.secondaryContainer)
                Spacer(Modifier.height(14.dp))
                Text("No lectures posted yet", style = MaterialTheme.typography.titleMedium)
                Detail("They show up here once your faculty add them.")
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            d.lectures.forEachIndexed { i, l ->
                Row(
                    Modifier.fillMaxWidth().staggerIn(i, "lec-${l.slNo}-${l.topic.hashCode()}")
                        .clip(segmentShape(i, d.lectures.size)).background(s.surfaceContainer).padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    val (tile, onTile) = toneAt(i)
                    ShapeTile(BlobCycle[i % BlobCycle.size], size = 44.dp, container = tile) {
                        Text(if (l.slNo > 0) "${l.slNo}" else "${i + 1}", style = MaterialTheme.typography.labelLarge, color = onTile, maxLines = 1)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Detail("${l.formattedDate.ifBlank { l.date }} · ${l.day}")
                        Text(l.topic.ifBlank { "No topic" }, style = MaterialTheme.typography.bodyLarge)
                        if (l.referenceMaterials.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (m in l.referenceMaterials) {
                                    val key = m.downloadPath
                                    DownloadChip(m.label.ifBlank { "Material" }, Icons.Rounded.Download, busy == key, busy == null) {
                                        download(key, "${code}_${m.label.ifBlank { "material" }}", "Course Material") { App.vtop { it.bytes("download_course_material", m.downloadPath) } }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A tonal pill with an icon: tap to download; it says so while the file is on its way. */
@Composable
private fun DownloadChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, busy: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val s = MaterialTheme.colorScheme
    Row(
        Modifier.clip(CircleShape).background(s.secondaryContainer.copy(alpha = if (enabled || busy) 1f else 0.5f))
            .clickable(enabled = enabled, onClick = onClick).padding(start = 12.dp, end = 16.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(18.dp), tint = s.onSecondaryContainer)
        Spacer(Modifier.width(8.dp))
        Text(if (busy) "Downloading..." else label, style = MaterialTheme.typography.labelLarge, color = s.onSecondaryContainer, maxLines = 1)
    }
}
