package com.minimallabs.vsync.feature.course

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.FolderArchive
import com.composables.icons.lucide.Lucide
import com.minimallabs.vsync.data.CourseClassEntry
import com.minimallabs.vsync.data.CourseOption
import com.minimallabs.vsync.data.CoursePageDetail
import com.minimallabs.vsync.data.ReferenceMaterial
import com.minimallabs.vsync.data.SlotsResponse
import com.minimallabs.vsync.feature.academics.DotKitButton
import com.minimallabs.vsync.feature.academics.DotKitEmpty
import com.minimallabs.vsync.feature.academics.DotKitError
import com.minimallabs.vsync.feature.academics.DotKitLoading
import com.minimallabs.vsync.feature.academics.DotKitSection
import com.minimallabs.vsync.feature.academics.DotKitTag
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotGroup
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.restroked

private val DotCourseZipIcon: ImageVector by lazy { Lucide.FolderArchive.restroked(1.4f) }
private val DotCourseDocIcon: ImageVector by lazy { Lucide.FileText.restroked(1.4f) }
private val DotCourseDownIcon: ImageVector by lazy { Lucide.Download.restroked(1.4f) }

private fun dotCourseType(type: String) = when (type.uppercase()) {
    "ETH" -> "Embedded Theory"
    "ELA" -> "Embedded Lab"
    "TH" -> "Theory"
    "LO" -> "Lab Only"
    "PJT" -> "Project"
    "SS" -> "Soft Skill"
    else -> type
}

// ------------------------------------------------------------------ course picker

/** The course picker: a dot-face count, then one outlined card per course (number, type tag, title, code). */
@Composable
internal fun DotCoursePage(
    courses: List<CourseOption>?,
    error: String?,
    loading: Boolean,
    onRetry: () -> Unit,
    onOpen: (CourseOption) -> Unit,
) {
    val c = LocalDot.current
    Page("Course Page", onRefresh = onRetry, refreshing = loading) {
        when {
            courses == null && error != null -> DotKitEmpty("Couldn't load courses", error, DotIcons.Course, "Retry", onRetry)
            courses == null -> DotKitLoading()
            courses.isEmpty() -> DotKitEmpty("No courses found", "VTOP lists no courses for this semester.", DotIcons.Course)
            else -> {
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(start = 2.dp, top = 2.dp)) {
                    Text("%02d".format(courses.size), style = DotType.statLarge, color = c.text, maxLines = 1)
                    Spacer(Modifier.width(14.dp))
                    MonoLabel(if (courses.size == 1) "Course this semester" else "Courses this semester", Modifier.padding(bottom = 10.dp), maxLines = 2)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    courses.forEachIndexed { i, course ->
                        DotCard(onClick = { onOpen(course) }, shape = RoundedCornerShape(26.dp), padding = PaddingValues(20.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MonoLabel("%02d".format(i + 1), color = c.textTertiary, style = DotType.labelSmall)
                                Spacer(Modifier.weight(1f))
                                DotKitTag(dotCourseType(course.courseType))
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(course.courseTitle, style = DotType.cardTitle, color = c.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            if (course.courseCode.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    MonoLabel(course.courseCode, Modifier.weight(1f), style = DotType.labelSmall)
                                    MonoLabel("↗", color = c.textTertiary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ faculty and slot

/** Pick a faculty and slot: the course as a header card, then the classes as a segmented list with initial discs. */
@Composable
internal fun DotSlotsPage(
    course: CourseOption,
    slots: SlotsResponse?,
    error: String?,
    loading: Boolean,
    onRetry: () -> Unit,
    onOpen: (CourseClassEntry) -> Unit,
) {
    val c = LocalDot.current
    Page(course.courseCode.ifBlank { "Classes" }, onRefresh = onRetry, refreshing = loading) {
        DotCard(Modifier.fillMaxWidth()) {
            Text(course.courseTitle, style = DotType.cardTitle, color = c.text, maxLines = 4, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (course.courseCode.isNotBlank()) DotKitTag(course.courseCode, tone = c.text)
                DotKitTag(dotCourseType(course.courseType))
            }
        }
        val entries = slots?.classEntries
        when {
            entries == null && error != null -> DotKitEmpty("Couldn't load classes", error, DotIcons.Faculty, "Retry", onRetry)
            entries == null -> DotKitLoading()
            entries.isEmpty() -> DotKitEmpty("No classes found", "No faculty or slots are listed for this course.", DotIcons.Faculty)
            else -> DotGroup("Pick a faculty and slot") {
                for (e in entries) row {
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpen(e) }.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(44.dp).clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape), contentAlignment = Alignment.Center) {
                            Text(
                                e.faculty.trim().firstOrNull()?.uppercase() ?: "?",
                                style = DotType.body.copy(fontWeight = FontWeight.W500), color = c.text, maxLines = 1,
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(e.faculty.ifBlank { "Faculty" }, style = DotType.body, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            MonoLabel("${dotCourseType(e.courseType)} · ${e.slot}", style = DotType.labelSmall, color = c.textSecondary, maxLines = 2)
                            if (e.classGroup.isNotBlank()) MonoLabel(e.classGroup, style = DotType.labelSmall, color = c.textTertiary, maxLines = 2)
                        }
                        Spacer(Modifier.width(8.dp))
                        MonoLabel("›", color = c.textTertiary, style = DotType.body)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ lectures

/**
 * Lectures and material: a header card (course, teacher, slot, bulk downloads as outlined pills), then a numbered,
 * segmented list of lectures with their reference materials as small download pills.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DotLecturesPage(
    entry: CourseClassEntry,
    detail: CoursePageDetail?,
    error: String?,
    loading: Boolean,
    busy: String?,
    onRetry: () -> Unit,
    onAll: (String) -> Unit,
    onSyllabus: (String) -> Unit,
    onMaterial: (ReferenceMaterial) -> Unit,
) {
    val c = LocalDot.current
    Page(entry.courseCode.ifBlank { "Lectures" }, onRefresh = onRetry, refreshing = loading) {
        val d = detail
        if (d == null) {
            if (error != null) DotKitEmpty("Couldn't load the course page", error, DotIcons.Course, "Retry", onRetry) else DotKitLoading()
            return@Page
        }
        val info = d.courseInfo
        DotCard(Modifier.fillMaxWidth()) {
            Text(info.courseTitle.ifBlank { entry.courseTitle }, style = DotType.cardTitle, color = c.text, maxLines = 4, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(info.faculty.ifBlank { entry.faculty }, style = DotType.bodySmall, color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val slot = info.slot.ifBlank { entry.slot }
                if (slot.isNotBlank()) DotKitTag(slot, tone = c.text)
                DotKitTag(dotCourseType(info.courseType))
            }
            val all = d.downloadAllPath?.takeIf { it.isNotBlank() }
            val syllabus = d.syllabusDownloadPath?.takeIf { it.isNotBlank() }
            if (all != null || syllabus != null) {
                Spacer(Modifier.height(16.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (all != null) DotKitButton(
                        if (busy == "all") "Downloading..." else "All materials", { onAll(all) },
                        enabled = busy == null, icon = DotCourseZipIcon,
                    )
                    if (syllabus != null) DotKitButton(
                        if (busy == "syllabus") "Downloading..." else "Syllabus", { onSyllabus(syllabus) },
                        enabled = busy == null, icon = DotCourseDocIcon,
                    )
                }
            }
        }
        DotKitSection("Lectures  ·  ${d.lectures.size}")
        if (d.lectures.isEmpty()) {
            DotKitEmpty("No lectures posted yet", "They show up here once your faculty add them.", DotIcons.Course)
        } else {
            DotGroup {
                d.lectures.forEachIndexed { i, l ->
                    row {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.Top) {
                            MonoLabel(
                                "%02d".format(if (l.slNo > 0) l.slNo else i + 1), Modifier.width(30.dp).padding(top = 2.dp),
                                color = c.textTertiary, style = DotType.labelSmall,
                            )
                            Column(Modifier.weight(1f)) {
                                MonoLabel("${l.formattedDate.ifBlank { l.date }} · ${l.day}", style = DotType.labelSmall, color = c.textSecondary, maxLines = 2)
                                Spacer(Modifier.height(4.dp))
                                Text(l.topic.ifBlank { "No topic" }, style = DotType.body, color = c.text)
                                if (l.referenceMaterials.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        for (m in l.referenceMaterials) {
                                            DotKitButton(
                                                if (busy == m.downloadPath) "Downloading..." else m.label.ifBlank { "Material" }, { onMaterial(m) },
                                                enabled = busy == null, icon = DotCourseDownIcon,
                                            )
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
}
