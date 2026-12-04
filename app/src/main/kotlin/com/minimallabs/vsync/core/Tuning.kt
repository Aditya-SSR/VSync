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
        Engine.configure(
            """{"requestTimeoutSecs":$timeout,"connectTimeoutSecs":${if (p.lowData) 25 else 15},"readRetries":$retries,"parallelFetches":$parallel}"""
        )
    }
}
