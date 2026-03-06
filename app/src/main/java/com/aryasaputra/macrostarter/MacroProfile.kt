package com.aryasaputra.macrostarter

import java.util.UUID

enum class MacroOrientation {
    PORTRAIT,
    LANDSCAPE
}

data class MacroProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val orientation: MacroOrientation,
    val resolutionWidth: Int,
    val resolutionHeight: Int,
    val appName: String,
    val iconText: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val isRunning: Boolean
)
