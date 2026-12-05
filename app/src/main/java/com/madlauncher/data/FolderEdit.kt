package com.madlauncher.data

/**
 * Pure merge for the home folder editor.
 *
 * The editor used to rebuild [FolderApp] rows from installed launcher activities,
 * keyed only by package name. That dropped shortcut members (a person, a chat
 * group, a file), collapsed two rows that share a package, and replaced a kept
 * app with whatever activity happened to be first in the catalog. A folder of
 * two shortcuts then failed the "two apps" check, so a rename never saved.
 */
object FolderEdit {
    data class EditedFolder(val title: String, val members: List<FolderApp>)

    fun key(index: Int, member: FolderApp): String = "$index:${member.id}"

    /** Contact groups and WhatsApp group chats, as opposed to a home folder. */
    fun isGroupShortcut(activityName: String, intentUri: String = ""): Boolean {
        if (activityName.startsWith("contact-group:")) return true
        if (activityName.endsWith("@g.us")) return true
        val uri = intentUri.lowercase()
        return "jid" in uri && "g.us" in uri
    }

    /**
     * Members that would be written for this selection, in folder order, then
     * newly added apps. May be shorter than two; [apply] refuses that.
     */
    fun assemble(
        existing: List<FolderApp>,
        keptKeys: Set<String>,
        additions: List<FolderApp> = emptyList(),
        maxMembers: Int = HomeLayout.FOLDER_MAX,
    ): List<FolderApp> {
        val kept = existing.filterIndexed { index, member -> key(index, member) in keptKeys }
        val appPackages = kept.filter { !it.isShortcut }.map { it.packageName }.toSet()
        val takenIds = kept.map { it.id }.toMutableSet()
        val addedPackages = HashSet<String>()
        val added = ArrayList<FolderApp>()
        for (candidate in additions) {
            val pkg = candidate.packageName
            if (pkg.isBlank() || pkg in appPackages || pkg in addedPackages) continue
            if (candidate.id in takenIds) continue
            addedPackages.add(pkg)
            takenIds.add(candidate.id)
            added.add(candidate)
        }
        return if (kept.size >= maxMembers) kept else (kept + added).take(maxMembers)
    }

    fun apply(
        existing: List<FolderApp>,
        title: String,
        fallbackTitle: String,
        keptKeys: Set<String>,
        additions: List<FolderApp> = emptyList(),
        maxMembers: Int = HomeLayout.FOLDER_MAX,
    ): EditedFolder? {
        val members = assemble(existing, keptKeys, additions, maxMembers)
        if (members.size < 2) return null
        val name = title.trim().ifBlank { fallbackTitle.trim() }.ifBlank { "Folder" }
        return EditedFolder(name, members)
    }
}
