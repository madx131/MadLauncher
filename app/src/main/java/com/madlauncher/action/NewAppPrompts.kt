package com.madlauncher.action

enum class NewAppPromptKind { COMMON, SHORTCUT }

data class NewAppPrompt(val packageName: String, val kind: NewAppPromptKind)

data class NewAppPlan(
    /** First sight of this phone: record every package and ask nothing. */
    val snapshotAll: Boolean,
    /** Packages to remember without a prompt (already named, or a sibling of a known short name). */
    val markKnown: Set<String>,
    val prompts: List<NewAppPrompt>,
)

/**
 * Which newly installed packages get a home-screen prompt.
 * An app Action Box already places in a command is silent, even if it also has a known short name.
 * Other known short names still offer that word. Everything else offers a 2–3 letter word.
 * The first empty [known] set only snapshots, so an existing phone is not walked through every app.
 */
object NewAppPrompts {
    fun plan(
        currentPackages: List<String>,
        known: Set<String>,
        skipped: Set<String>,
        shortcutPackages: Set<String>,
        commonIdByPackage: Map<String, String>,
        recognizedPackages: Set<String> = emptySet(),
    ): NewAppPlan {
        if (known.isEmpty()) {
            return NewAppPlan(
                snapshotAll = true,
                markKnown = currentPackages.toSet(),
                prompts = emptyList(),
            )
        }
        val silent = mutableSetOf<String>()
        val prompts = mutableListOf<NewAppPrompt>()
        val claimed = mutableSetOf<String>()
        for (pkg in currentPackages) {
            if (pkg in known || pkg in skipped) continue
            val commonId = commonIdByPackage[pkg]
            val siblingKnown = commonId != null && (
                commonId in claimed ||
                    commonIdByPackage.any { (other, id) ->
                        id == commonId && other != pkg && other in known
                    }
                )
            when {
                pkg in shortcutPackages || siblingKnown -> silent.add(pkg)
                pkg in recognizedPackages -> silent.add(pkg)
                commonId != null -> {
                    prompts.add(NewAppPrompt(pkg, NewAppPromptKind.COMMON))
                    claimed.add(commonId)
                }
                else -> prompts.add(NewAppPrompt(pkg, NewAppPromptKind.SHORTCUT))
            }
        }
        return NewAppPlan(snapshotAll = false, markKnown = silent, prompts = prompts)
    }
}
