package com.minimallabs.vsync.feature.da

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.data.AssignmentDetail
import com.minimallabs.vsync.data.DigitalAssignment
import com.minimallabs.vsync.feature.academics.DotKitButton
import com.minimallabs.vsync.feature.academics.DotKitEmpty
import com.minimallabs.vsync.feature.academics.DotKitError
import com.minimallabs.vsync.feature.academics.DotKitLoading
import com.minimallabs.vsync.feature.academics.DotKitRow
import com.minimallabs.vsync.feature.academics.DotKitTag
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.dot.DotBar
import com.minimallabs.vsync.ui.dot.DotCard
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotIcons
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel

/** The same test the Pixel tile uses for "this one is in". */
private fun dotDaSubmitted(d: AssignmentDetail): Boolean =
    d.canDaDownload || d.submissionStatus.isNotBlank() && !d.submissionStatus.lowercase().contains("not")

/** Still waiting for the student: not submitted and VTOP still lets them upload. */
private fun dotDaOpen(d: AssignmentDetail): Boolean = !dotDaSubmitted(d) && d.canUpdate

// ------------------------------------------------------------------ list

/**
 * DA Upload in the Dot style: a hero with how many assignments still need a file (red while any do) and a
 * segmented bar of everything submitted so far, then one outlined card per course with its own segmented bar.
 */
@Composable
internal fun DotDaListPage(
    rows: List<DigitalAssignment>?,
    error: String?,
    onRetry: () -> Unit,
    onOpen: (DigitalAssignment) -> Unit,
) {
    val c = LocalDot.current
    Page("DA Upload", subtitle = rows?.let { "${it.size} ${if (it.size == 1) "course" else "courses"}" }) {
        when {
            rows == null && error != null -> DotKitEmpty("Couldn't load assignments", error, DotIcons.Upload, "Retry", onRetry)
            rows == null -> DotKitLoading()
            rows.isEmpty() -> DotKitEmpty("No digital assignments", "Nothing is listed for this semester.", DotIcons.Upload)
            else -> {
                val all = rows.flatMap { it.details }
                val toSubmit = all.count { dotDaOpen(it) }
                val done = all.count { dotDaSubmitted(it) }
                if (all.isNotEmpty()) {
                    DotCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                MonoLabel("To submit", style = DotType.labelSmall)
                                Spacer(Modifier.height(6.dp))
                                Text("%02d".format(toSubmit), style = DotType.statLarge, color = if (toSubmit > 0) c.accent else c.text, maxLines = 1)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                MonoLabel("Submitted", style = DotType.labelSmall)
                                Spacer(Modifier.height(4.dp))
                                Text("$done / ${all.size}", style = DotType.cardTitle, color = c.text, maxLines = 1)
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        DotBar(done.toFloat() / all.size, segments = 28, height = 6.dp)
                    }
                }
                for (a in rows) {
                    val total = a.details.size
                    val submitted = a.details.count { dotDaSubmitted(it) }
                    val waiting = a.details.count { dotDaOpen(it) }
                    DotCard(Modifier.fillMaxWidth(), onClick = { onOpen(a) }, shape = RoundedCornerShape(26.dp), padding = PaddingValues(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MonoLabel(a.courseCode, Modifier.weight(1f), color = c.textSecondary, style = DotType.labelSmall)
                            MonoLabel(a.courseType, color = c.textTertiary, style = DotType.labelSmall)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(a.courseTitle, style = DotType.cardTitle, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (a.faculty.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(a.faculty, style = DotType.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.height(16.dp))
                        if (total > 0) {
                            DotBar(submitted.toFloat() / total, segments = total.coerceAtMost(24), height = 6.dp)
                            Spacer(Modifier.height(10.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MonoLabel("$total assignment${if (total == 1) "" else "s"}", Modifier.weight(1f), style = DotType.labelSmall)
                            if (waiting > 0) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(c.accent))
                                Spacer(Modifier.width(8.dp))
                                MonoLabel("$waiting to submit", color = c.accent, style = DotType.labelSmall)
                            } else if (total > 0) {
                                MonoLabel("$submitted/$total in", color = c.textSecondary, style = DotType.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ one course

/**
 * One course's assignments: a header card with the title and a segmented progress bar, then a card per assignment
 * with its due date, marks, a status tag and the actions (upload / update, question paper, my submission).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DotDaDetailPage(
    assignment: DigitalAssignment,
    busy: Boolean,
    message: String?,
    onUpload: (AssignmentDetail) -> Unit,
    onDownload: (String, String) -> Unit,
) {
    val c = LocalDot.current
    val total = assignment.details.size
    val submitted = assignment.details.count { dotDaSubmitted(it) }
    Page(assignment.courseCode, subtitle = "${assignment.courseType} · ${assignment.faculty}") {
        DotCard(Modifier.fillMaxWidth()) {
            Text(assignment.courseTitle, style = DotType.cardTitle, color = c.text, maxLines = 4, overflow = TextOverflow.Ellipsis)
            if (total > 0) {
                Spacer(Modifier.height(16.dp))
                DotBar(submitted.toFloat() / total, segments = total.coerceAtMost(24), height = 6.dp)
                Spacer(Modifier.height(10.dp))
                MonoLabel("$submitted of $total submitted", style = DotType.labelSmall)
            }
        }
        if (busy) DotKitLoading(vertical = 8.dp)
        message?.let { DotKitError(it) }
        if (assignment.details.isEmpty()) DotKitEmpty("Nothing posted", "No assignments posted for this course.", DotIcons.Upload)
        assignment.details.forEachIndexed { i, d ->
            val done = dotDaSubmitted(d)
            val tone = if (done) c.text else if (d.canUpdate) c.textSecondary else c.accent
            DotCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp), padding = PaddingValues(20.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    MonoLabel("%02d".format(i + 1), Modifier.padding(top = 4.dp, end = 12.dp), color = c.textTertiary, style = DotType.labelSmall)
                    Text(d.assignmentTitle, style = DotType.cardTitle, color = c.text, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(10.dp))
                    DotKitTag(
                        if (done) "Submitted" else if (d.canUpdate) "Pending" else "Missed Deadline",
                        tone = tone, line = if (done) c.outlineStrong else tone,
                    )
                }
                Spacer(Modifier.height(14.dp))
                DotDivider()
                Spacer(Modifier.height(8.dp))
                DotKitRow("Due", d.dueDate)
                DotKitRow("Max mark", d.maxAssignmentMark)
                DotKitRow("Weightage", d.assignmentWeightageMark)
                if (d.submissionStatus.isNotBlank()) DotKitRow("Status", d.submissionStatus)
                val canQp = d.canQpDownload && d.qpDownloadUrl.isNotEmpty()
                val canDa = d.canDaDownload && d.daDownloadUrl.isNotEmpty()
                if (d.canUpdate || canQp || canDa) {
                    Spacer(Modifier.height(12.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (d.canUpdate) DotKitButton(if (done) "Update" else "Upload", { onUpload(d) }, filled = true, enabled = !busy, icon = DotIcons.Upload)
                        if (canQp) DotKitButton("Question Paper", { onDownload(d.qpDownloadUrl, "${d.assignmentTitle}_question") }, enabled = !busy)
                        if (canDa) DotKitButton("My Submission", { onDownload(d.daDownloadUrl, "${d.assignmentTitle}_submission") }, enabled = !busy)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ OTP dialog field

/** A pill field for the six-digit OTP inside the Dot alert; the error, if any, sits under it in red. */
@Composable
internal fun DotDaOtpField(value: String, onChange: (String) -> Unit, error: String?) {
    val c = LocalDot.current
    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier.fillMaxWidth().height(52.dp).clip(CircleShape).background(c.bg).border(1.dp, if (error != null) c.accent else c.outlineStrong, CircleShape)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = value, onValueChange = onChange, singleLine = true,
                textStyle = DotType.data.copy(color = c.text, letterSpacing = 4.sp),
                cursorBrush = SolidColor(c.text),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) MonoLabel("Enter OTP", color = c.textTertiary, style = DotType.labelSmall)
                        inner()
                    }
                },
            )
        }
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error, style = DotType.bodySmall, color = c.accent)
        }
    }
}
