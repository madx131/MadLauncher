package com.madlauncher.action

/** Actions offered when a bare app name is typed in Action Box. */
data class AppChoice(
    val label: String,
    val packageName: String,
    val shortcutId: String?,
    val canSearch: Boolean,
    val canPost: Boolean,
    val canAsk: Boolean,
    val browserUrl: String?,
)
