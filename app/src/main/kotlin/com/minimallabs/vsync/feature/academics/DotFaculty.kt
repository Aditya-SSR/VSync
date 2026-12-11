package com.minimallabs.vsync.feature.academics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.X
import com.minimallabs.vsync.data.FacultyBrief
import com.minimallabs.vsync.data.FacultyDetails
import com.minimallabs.vsync.ui.Page
import com.minimallabs.vsync.ui.dot.DotDivider
import com.minimallabs.vsync.ui.dot.DotType
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.MonoLabel
import com.minimallabs.vsync.ui.dot.restroked

private val DotFacSearchIcon: ImageVector by lazy { Lucide.Search.restroked(1.4f) }
private val DotFacClearIcon: ImageVector by lazy { Lucide.X.restroked(1.4f) }

private fun dotFacInitial(name: String): String =
    stripFacultyTitle(name).firstOrNull { it.isLetter() }?.uppercaseChar()?.toString() ?: "#"

/**
 * Faculty Info in the Dot style: a pill search field, then the A-Z list with a mono letter above each new
 * initial and an outlined initial disc on every row. [onOpen] opens the details sheet (see [DotFacultySheetBody]).
 */
@Composable
internal fun DotFacultyPage(
    all: List<FacultyBrief>,
    shown: List<FacultyBrief>,
    query: String,
    onQuery: (String) -> Unit,
    onOpen: (FacultyBrief) -> Unit,
) {
    val c = LocalDot.current
    Page(
        "Faculty Info", scroll = false,
        subtitle = if (all.isEmpty()) null else if (query.isBlank()) "${all.size} faculty" else "${shown.size} of ${all.size}",
    ) {
        Row(
            Modifier.fillMaxWidth().height(52.dp).clip(CircleShape).background(c.surface).border(1.dp, c.outline, CircleShape)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(DotFacSearchIcon, null, Modifier.size(20.dp), tint = c.textSecondary)
            Spacer(Modifier.width(12.dp))
            BasicTextField(
                value = query, onValueChange = onQuery, singleLine = true,
                textStyle = DotType.body.copy(color = c.text), cursorBrush = SolidColor(c.text),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) MonoLabel("Search faculty", color = c.textTertiary, style = DotType.labelSmall)
                        inner()
                    }
                },
            )
            if (query.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    DotFacClearIcon, "Clear", Modifier.size(32.dp).clip(CircleShape).clickable { onQuery("") }.padding(6.dp),
                    tint = c.textSecondary,
                )
            }
        }
        if (all.isEmpty()) DotKitError("Could not load faculty list. Please try again.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
            itemsIndexed(shown, key = { _, f -> f.empId + f.facultyName }) { i, f ->
                Column {
                    val letter = dotFacInitial(f.facultyName)
                    val newLetter = query.isBlank() && (i == 0 || dotFacInitial(shown[i - 1].facultyName) != letter)
                    if (newLetter) MonoLabel(letter, Modifier.padding(start = 8.dp, top = if (i == 0) 4.dp else 18.dp, bottom = 8.dp), color = c.textTertiary)
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.surface)
                            .clickable { onOpen(f) }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(44.dp).clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape), contentAlignment = Alignment.Center) {
                            Text(letter, style = DotType.body.copy(fontWeight = FontWeight.W500), color = c.text, maxLines = 1)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(f.facultyName, style = DotType.body.copy(fontWeight = FontWeight.W500), color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (f.designation.isNotBlank()) Text(f.designation, style = DotType.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (f.schoolOrCentre.isNotBlank()) MonoLabel(f.schoolOrCentre, style = DotType.labelSmall, color = c.textTertiary)
                        }
                        Spacer(Modifier.width(8.dp))
                        MonoLabel("›", color = c.textTertiary, style = DotType.body)
                    }
                }
            }
            item { Spacer(Modifier.height(120.dp)) }
        }
    }
}

/** The body of the faculty details sheet: name, designation, a dotted rule, then the fields and open hours. */
@Composable
internal fun DotFacultySheetBody(f: FacultyBrief, details: FacultyDetails?, error: String?) {
    val c = LocalDot.current
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 36.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(CircleShape).border(1.dp, c.outlineStrong, CircleShape), contentAlignment = Alignment.Center) {
                Text(dotFacInitial(f.facultyName), style = DotType.cardTitle, color = c.text, maxLines = 1)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(f.facultyName, style = DotType.cardTitle, color = c.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (f.designation.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    MonoLabel(f.designation, style = DotType.labelSmall, maxLines = 2)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        DotDivider()
        Spacer(Modifier.height(12.dp))
        when {
            details != null -> {
                DotKitRow("Department", details.department)
                DotKitRow("School", details.schoolCentre)
                DotKitRow("Email", details.email)
                DotKitRow("Cabin", details.cabinNumber)
                if (details.officeHours.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    DotKitSection("Open hours", Modifier.padding(start = 0.dp))
                    Spacer(Modifier.height(4.dp))
                    for (h in details.officeHours) DotKitRow(h.day, h.timings)
                }
            }
            error != null -> DotKitError(error)
            else -> DotKitLoading()
        }
    }
}
