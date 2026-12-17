package com.example.tvlauncher

import android.graphics.Color

/** One tile in the bottom bar. Either [packageName] (launch an app) or [url] (open a link). */
data class TileSpec(
    val title: String,
    val subtitle: String? = null,
    val packageName: String? = null,
    val url: String? = null,
    val background: Int = Color.WHITE,
    val foreground: Int = Color.BLACK,
)

/** Edit this file to change the apps shown on the launcher. Package names are examples. */
object AppConfig {

    /** App used by the "ТВ" source (live TV). Check the package name on your device. */
    const val LIVE_TV_PACKAGE = "com.android.tv"

    /** Bottom bar tiles, left to right. A missing app shows a short message instead of crashing. */
    val bottomTiles = listOf(
        TileSpec(
            title = "Живое ТВ",
            subtitle = "Спутник",
            packageName = LIVE_TV_PACKAGE,
            background = 0xFF1A9BA8.toInt(),
            foreground = Color.WHITE,
        ),
        TileSpec(
            title = "Internet",
            url = "https://www.google.com",
            background = 0xFF3D5AFE.toInt(),
            foreground = Color.WHITE,
        ),
        TileSpec(
            title = "NETFLIX",
            packageName = "com.netflix.ninja",
            foreground = 0xFFE50914.toInt(),
        ),
        TileSpec(
            title = "YouTube",
            packageName = "com.google.android.youtube.tv",
            foreground = 0xFFFF0000.toInt(),
        ),
    )
}
