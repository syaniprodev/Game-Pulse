package com.gamepulse.ui.util

import androidx.compose.ui.graphics.Color

fun Color.toHex(): String = "#%06X".format(0xFFFFFF and this.value.toLong().toInt())

internal fun parseHexColor(hex: String): Long? {
    val cleaned = hex.removePrefix("#")
    if (cleaned.length != 6 || cleaned.any { it.digitToIntOrNull(16) == null }) return null
    return 0xFF000000L or cleaned.toLong(16)
}

fun String.toComposeColor(): Color? = parseHexColor(this)?.let { Color(it) }
