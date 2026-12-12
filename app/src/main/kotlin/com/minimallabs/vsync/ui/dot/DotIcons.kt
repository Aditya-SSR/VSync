package com.minimallabs.vsync.ui.dot

import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.CalendarDays
import com.composables.icons.lucide.ClipboardCheck
import com.composables.icons.lucide.ClipboardList
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Coffee
import com.composables.icons.lucide.Ellipsis
import com.composables.icons.lucide.FingerprintPattern
import com.composables.icons.lucide.Github
import com.composables.icons.lucide.Globe
import com.composables.icons.lucide.GraduationCap
import com.composables.icons.lucide.Hash
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.KeyRound
import com.composables.icons.lucide.LayoutDashboard
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.MailCheck
import com.composables.icons.lucide.MapPin
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Hand
import com.composables.icons.lucide.Plane
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.ShieldCheck
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.Sun
import com.composables.icons.lucide.SunMoon
import com.composables.icons.lucide.Sunset
import com.composables.icons.lucide.Trophy
import com.composables.icons.lucide.Upload
import com.composables.icons.lucide.User
import com.composables.icons.lucide.Users

/**
 * The Dot style's icons: Lucide's thin line set, redrawn at a lighter stroke so they sit next to the
 * dot-matrix type. ISC licence (see assets/licenses/Lucide-ISC.txt).
 */
object DotIcons {
    const val STROKE = 1.4f
    private val cache = HashMap<ImageVector, ImageVector>()
    private fun t(v: ImageVector) = cache.getOrPut(v) { v.restroked(STROKE) }

    val Home get() = t(Lucide.House)
    val Timetable get() = t(Lucide.CalendarDays)
    val Academics get() = t(Lucide.GraduationCap)
    val Account get() = t(Lucide.User)

    val Attendance get() = t(Lucide.ClipboardCheck)
    val Marks get() = t(Lucide.ClipboardList)
    val Exams get() = t(Lucide.CalendarClock)
    val Course get() = t(Lucide.BookOpen)
    val Calendar get() = t(Lucide.Calendar)
    val Grades get() = t(Lucide.Trophy)
    val Biometric get() = t(Lucide.FingerprintPattern)
    val Upload get() = t(Lucide.Upload)
    val Outing get() = t(Lucide.Plane)
    val Faculty get() = t(Lucide.Users)
    val Web get() = t(Lucide.Globe)
    val Github get() = t(Lucide.Github)
    val More get() = t(Lucide.Ellipsis)

    val Profiles get() = t(Lucide.Users)
    val Key get() = t(Lucide.KeyRound)
    val Sync get() = t(Lucide.RefreshCw)
    val Mail get() = t(Lucide.MailCheck)
    val Appearance get() = t(Lucide.SunMoon)
    val Customize get() = t(Lucide.LayoutDashboard)
    val Dock get() = t(Lucide.Hand)
    val Technical get() = t(Lucide.SlidersHorizontal)
    val Privacy get() = t(Lucide.ShieldCheck)
    val About get() = t(Lucide.Info)
    val Logout get() = t(Lucide.LogOut)

    val Clock get() = t(Lucide.Clock)
    val Free get() = t(Lucide.Coffee)
    val Place get() = t(Lucide.MapPin)
    val Tag get() = t(Lucide.Hash)
    val Back get() = t(Lucide.ArrowLeft)
    val Update get() = t(Lucide.Download)
    val Morning get() = t(Lucide.Sun)
    val Afternoon get() = t(Lucide.Sunset)
}

/** A copy of a stroke-based vector with every stroke redrawn at [width]. */
fun ImageVector.restroked(width: Float, cap: StrokeCap? = null, join: StrokeJoin? = null): ImageVector {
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
                b.addGroup(
                    node.name, node.rotation, node.pivotX, node.pivotY, node.scaleX, node.scaleY,
                    node.translationX, node.translationY, node.clipPathData,
                )
                node.forEach(::copy)
                b.clearGroup()
            }
        }
    }
    root.forEach(::copy)
    return b.build()
}
