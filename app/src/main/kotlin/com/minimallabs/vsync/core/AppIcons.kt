package com.minimallabs.vsync.core

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.Color
import com.minimallabs.vsync.R

/** Launcher icon variants, backed by activity-alias enable states (exactly one enabled). */
object AppIcons {
    /**
     * One icon: a mark on a background. [mark] is the mark's drawable (already coloured), or null for
     * the V-Sync vector, which is white on [from]..[to] (the one gradient we kept). The other three are flat colours
     * ([from] == [to]); [ink] is the mark's colour, used for the check badge in the picker.
     */
    class Variant(
        val key: String, val label: String, val note: String, val alias: String,
        val from: Color, val to: Color, val mark: Int?, val ink: Color = Color.White,
    )

    // Keys and aliases are the old ones (an enabled alias must never vanish).
    val all = listOf(
        Variant("default", "V-Sync", "The original", "MainActivityDefault", Color(0xFF5B94FF), Color(0xFF1C47D6), null),
        Variant("classy", "Classy", "Gold on black", "MainActivityClassy", Color(0xFF15171C), Color(0xFF15171C), R.drawable.ic_launcher_fg_classy, Color(0xFFE8C46F)),
        Variant("glassy", "Elyra", "Green on mint", "MainActivityGlassy", Color(0xFFDCF2E3), Color(0xFFDCF2E3), R.drawable.ic_launcher_fg_glassy, Color(0xFF146B4E)),
        Variant("rainbow", "Veyra", "White on red", "MainActivityRainbow", Color(0xFFC9303C), Color(0xFFC9303C), R.drawable.ic_launcher_fg_rainbow, Color.White),
    )

    /** Icons that were offered once and are gone: still in the manifest (disabled) so no phone is left without a launcher entry. */
    private val retired = listOf("MainActivityLilac", "MainActivityPaper")

    // The aliases live in the code namespace, which stays com.minimallabs.vsync even for the .dev build.
    private fun component(context: Context, alias: String) = ComponentName(context.packageName, "com.minimallabs.vsync.$alias")

    fun current(context: Context): String {
        val pm = context.packageManager
        for (v in all) {
            val enabled = when (pm.getComponentEnabledSetting(component(context, v.alias))) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> v.key == "default"
                else -> false
            }
            if (enabled) return v.key
        }
        return "default"
    }

    /** At startup: a phone that still has a retired icon selected goes back to the default one. */
    fun settle(context: Context) {
        val pm = context.packageManager
        val onRetired = retired.any { pm.getComponentEnabledSetting(component(context, it)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED }
        if (onRetired) set(context, "default")
    }

    fun set(context: Context, key: String) {
        val pm = context.packageManager
        // Enable the new one first so the launcher never has zero entries.
        all.firstOrNull { it.key == key }?.let {
            pm.setComponentEnabledSetting(component(context, it.alias), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        }
        for (v in all) if (v.key != key) {
            pm.setComponentEnabledSetting(component(context, v.alias), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        }
        for (a in retired) pm.setComponentEnabledSetting(component(context, a), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
    }
}
