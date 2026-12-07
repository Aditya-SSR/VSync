package com.minimallabs.vsync.core

import com.minimallabs.vsync.bridge.Engine
import com.minimallabs.vsync.data.Prefs

/** Turns the Technical preferences into what the scraper is told. Low-data mode is a profile on top of them. */
object Tuning {
    const val DEFAULT_TIMEOUT = 45
    const val DEFAULT_RETRIES = 1

    fun apply(p: Prefs) {
        // Low-data mode is for slow or metered links: patient, persistent and one request at a time.
        val parallel = p.parallelFetch && !p.lowData
        val retries = if (p.lowData) maxOf(p.readRetries, 2) else p.readRetries
        val timeout = if (p.lowData) maxOf(p.requestTimeoutSecs, 60) else p.requestTimeoutSecs
        // Debug builds only: the scraper saves the outing pages it reads, so parsers can be checked against the real layout.
        val dir = java.io.File(App.context.filesDir, "capture").absolutePath.replace('\\', '/')
        val capture = if (com.minimallabs.vsync.BuildConfig.DEBUG) ""","captureDir":"$dir"""" else ""
        Engine.configure(
            """{"requestTimeoutSecs":$timeout,"connectTimeoutSecs":${if (p.lowData) 25 else 15},"readRetries":$retries,"parallelFetches":$parallel$capture}"""
        )
    }
}
