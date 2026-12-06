package com.madlauncher.data

/**
 * Nav-bar shortcuts on a sideloaded install need MAD's accessibility service.
 * MAD OS draws the buttons itself, so the Note 7 is never sent to Accessibility.
 */
object NavShortcutAccess {
    enum class ToggleResult { TURN_ON, TURN_OFF, ASK_ACCESSIBILITY }

    fun onToggle(turningOn: Boolean, madOs: Boolean, serviceEnabled: Boolean): ToggleResult {
        if (!turningOn) return ToggleResult.TURN_OFF
        if (madOs || serviceEnabled) return ToggleResult.TURN_ON
        return ToggleResult.ASK_ACCESSIBILITY
    }

    /** After the user returns from Accessibility settings. True keeps the toggle on. */
    fun keepEnabled(madOs: Boolean, serviceEnabled: Boolean): Boolean = madOs || serviceEnabled
}

enum class NavShortcutA11yNote { OPENING, STILL_OFF }
