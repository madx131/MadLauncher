package com.madlauncher.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ContactEntry(
    val id: String,
    val name: String,
    val phone: String? = null,
    val email: String? = null,
    /** From MAD notification / conversation history, not the device address book. */
    val fromAppHistory: Boolean = false,
)

data class ContactGroup(
    val id: String,
    val title: String,
    val count: Int,
    /** System favorites list. Shown only when it has a picture. */
    val starred: Boolean = false,
)

/** A WhatsApp group the app has shared with the launcher, including its photo. */
data class WhatsAppGroupShortcut(
    val packageName: String,
    val shortcutId: String,
    val title: String,
    val icon: android.graphics.Bitmap?,
)

class ContactsRepository(private val context: Context) {
    fun hasPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun byId(id: String): ContactEntry? = withContext(Dispatchers.IO) {
        if (!hasPermission() || id.isBlank()) return@withContext null
        val phone = queryPhoneRows("${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?", arrayOf(id), 1).firstOrNull()
        val email = queryEmailRows("${ContactsContract.CommonDataKinds.Email.CONTACT_ID} = ?", arrayOf(id), 1).firstOrNull()
        when {
            phone != null && email != null -> phone.copy(email = email.email)
            else -> phone ?: email
        }
    }

    suspend fun search(query: String, emails: Boolean = false, limit: Int = 80): List<ContactEntry> = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext emptyList()
        val q = query.trim()
        if (emails) queryEmails(q, limit) else queryPhones(q, limit)
    }

    private fun queryPhones(query: String, limit: Int): List<ContactEntry> {
        val needles = NameKey.needles(query)
        if (needles.isEmpty()) return queryPhoneRows(null, null, limit)
        val out = linkedMapOf<String, ContactEntry>()
        val column = foldedColumn(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
        for (needle in needles) {
            for (entry in queryPhoneRows("$column LIKE ?", arrayOf("%$needle%"), limit)) {
                out.putIfAbsent(entry.id, entry)
            }
        }
        return out.values.toList()
    }

    private fun queryPhoneRows(selection: String?, args: Array<String>?, limit: Int): List<ContactEntry> {
        val cr = context.contentResolver
        val cursor = cr.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
            ),
            selection,
            args,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
        ) ?: return emptyList()
        val out = LinkedHashMap<String, ContactEntry>()
        cursor.use {
            val idIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (it.moveToNext()) {
                val id = it.getString(idIdx) ?: continue
                if (out.containsKey(id)) continue
                out[id] = ContactEntry(
                    id = id,
                    name = it.getString(nameIdx) ?: "Unknown",
                    phone = it.getString(numIdx),
                )
            }
        }
        return out.values.toList().take(limit)
    }

    private fun queryEmails(query: String, limit: Int): List<ContactEntry> {
        val needles = NameKey.needles(query)
        if (needles.isEmpty()) return queryEmailRows(null, null, limit)
        val out = linkedMapOf<String, ContactEntry>()
        val column = foldedColumn(ContactsContract.CommonDataKinds.Email.DISPLAY_NAME)
        for (needle in needles) {
            for (entry in queryEmailRows("$column LIKE ?", arrayOf("%$needle%"), limit)) {
                out.putIfAbsent(entry.id, entry)
            }
        }
        return out.values.toList()
    }

    private fun queryEmailRows(selection: String?, args: Array<String>?, limit: Int): List<ContactEntry> {
        val cr = context.contentResolver
        val cursor = cr.query(
            ContactsContract.CommonDataKinds.Email.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Email.CONTACT_ID,
                ContactsContract.CommonDataKinds.Email.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Email.ADDRESS,
            ),
            selection,
            args,
            "${ContactsContract.CommonDataKinds.Email.DISPLAY_NAME} ASC",
        ) ?: return emptyList()
        val out = LinkedHashMap<String, ContactEntry>()
        cursor.use {
            val idIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Email.CONTACT_ID)
            val nameIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Email.DISPLAY_NAME)
            val mailIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
            while (it.moveToNext()) {
                val id = it.getString(idIdx) ?: continue
                if (out.containsKey(id)) continue
                out[id] = ContactEntry(
                    id = id,
                    name = it.getString(nameIdx) ?: "Unknown",
                    email = it.getString(mailIdx),
                )
            }
        }
        return out.values.toList().take(limit)
    }

    /** Contacts stored under a chat app's account, such as WhatsApp. */
    fun searchForAccount(query: String, accountType: String, limit: Int = 12): List<ContactEntry> {
        if (!hasPermission() || accountType.isBlank()) return emptyList()
        val cr = context.contentResolver
        val nameCol = ContactsContract.RawContacts.DISPLAY_NAME_PRIMARY
        val selection = buildString {
            append("${ContactsContract.RawContacts.ACCOUNT_TYPE}=?")
            if (query.isNotBlank()) append(" AND $nameCol LIKE ?")
        }
        val args = if (query.isBlank()) {
            arrayOf(accountType)
        } else {
            arrayOf(accountType, "%${query.trim()}%")
        }
        val cursor = cr.query(
            ContactsContract.RawContacts.CONTENT_URI,
            arrayOf(ContactsContract.RawContacts.CONTACT_ID, nameCol),
            selection,
            args,
            "$nameCol ASC",
        ) ?: return emptyList()
        val ids = LinkedHashMap<String, String>()
        cursor.use {
            val idIdx = it.getColumnIndex(ContactsContract.RawContacts.CONTACT_ID)
            val nameIdx = it.getColumnIndex(nameCol)
            while (it.moveToNext() && ids.size < limit) {
                val id = it.getString(idIdx) ?: continue
                ids.putIfAbsent(id, it.getString(nameIdx) ?: "Unknown")
            }
        }
        if (ids.isEmpty()) return emptyList()
        val phones = phonesFor(ids.keys.toList())
        return ids.map { (id, name) ->
            ContactEntry(id = id, name = name, phone = phones[id])
        }
    }

    /**
     * People for one chat app. Tries that app's account, then the contact rows it attaches
     * to ordinary phone contacts, then any matching phone-book name.
     * Blank [query] lists people (browse), same as typing a name.
     */
    fun searchForChat(query: String, accountType: String?, mimes: List<String>, limit: Int = 12): List<ContactEntry> {
        if (!hasPermission()) return emptyList()
        val out = LinkedHashMap<String, ContactEntry>()
        if (!accountType.isNullOrBlank()) {
            runCatching { searchForAccount(query, accountType, limit) }.getOrNull()?.forEach { out.putIfAbsent(it.id, it) }
        }
        if (out.size < limit && mimes.isNotEmpty() && query.isNotBlank()) {
            runCatching { searchByMimes(query, mimes, limit) }.getOrNull()?.forEach { entry ->
                if (out.size < limit) out.putIfAbsent(entry.id, entry)
            }
        }
        if (out.size < limit) {
            runCatching { queryPhones(query, limit) }.getOrNull()?.forEach { entry ->
                if (out.size < limit) out.putIfAbsent(entry.id, entry)
            }
        }
        return out.values.toList().take(limit)
    }

    private fun searchByMimes(query: String, mimes: List<String>, limit: Int): List<ContactEntry> {
        if (mimes.isEmpty() || query.isBlank()) return emptyList()
        val nameCol = ContactsContract.Data.DISPLAY_NAME
        val placeholders = mimes.joinToString(",") { "?" }
        val cursor = context.contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(ContactsContract.Data.CONTACT_ID, nameCol),
            "${ContactsContract.Data.MIMETYPE} IN ($placeholders) AND $nameCol LIKE ?",
            (mimes + "%${query.trim()}%").toTypedArray(),
            "$nameCol ASC",
        ) ?: return emptyList()
        val ids = LinkedHashMap<String, String>()
        cursor.use {
            val idIdx = it.getColumnIndex(ContactsContract.Data.CONTACT_ID)
            val nameIdx = it.getColumnIndex(nameCol)
            if (idIdx < 0 || nameIdx < 0) return emptyList()
            while (it.moveToNext() && ids.size < limit) {
                val id = it.getString(idIdx) ?: continue
                ids.putIfAbsent(id, it.getString(nameIdx) ?: "Unknown")
            }
        }
        if (ids.isEmpty()) return emptyList()
        val phones = phonesFor(ids.keys.toList())
        return ids.map { (id, name) -> ContactEntry(id = id, name = name, phone = phones[id]) }
    }

    /** Data-row id for a chat app's call or message mime, when the contact has one. */
    fun dataUri(contactId: String, mime: String): android.net.Uri? {
        if (!hasPermission() || contactId.isBlank() || mime.isBlank()) return null
        val cr = context.contentResolver
        val cursor = cr.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(ContactsContract.Data._ID),
            "${ContactsContract.Data.CONTACT_ID}=? AND ${ContactsContract.Data.MIMETYPE}=?",
            arrayOf(contactId, mime),
            null,
        ) ?: return null
        cursor.use {
            if (!it.moveToFirst()) return null
            val id = it.getLong(0)
            return android.content.ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, id)
        }
    }

    private fun phonesFor(ids: List<String>): Map<String, String> {
        if (ids.isEmpty()) return emptyMap()
        val placeholders = ids.joinToString(",") { "?" }
        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
            ),
            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} IN ($placeholders)",
            ids.toTypedArray(),
            null,
        ) ?: return emptyMap()
        val out = LinkedHashMap<String, String>()
        cursor.use {
            val idIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val numIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (it.moveToNext()) {
                val id = it.getString(idIdx) ?: continue
                val number = it.getString(numIdx) ?: continue
                out.putIfAbsent(id, number)
            }
        }
        return out
    }

    fun groups(query: String, limit: Int = 80): List<ContactGroup> {
        if (!hasPermission()) return emptyList()
        val visible = readGroups(requireVisible = true)
        val rows = if (visible.isNotEmpty()) visible else readGroups(requireVisible = false)
        val needle = NameKey.fold(query)
        val matched = if (needle.isEmpty()) rows else rows.filter { NameKey.fold(it.title).contains(needle) }
        return matched.take(limit)
    }

    private fun readGroups(requireVisible: Boolean): List<ContactGroup> {
        val selection = buildString {
            append("${ContactsContract.Groups.DELETED}=0")
            if (requireVisible) append(" AND ${ContactsContract.Groups.GROUP_VISIBLE}=1")
        }
        val fromSummary = queryGroupRows(ContactsContract.Groups.CONTENT_SUMMARY_URI, selection, withCount = true)
        if (fromSummary.isNotEmpty()) return fromSummary
        return queryGroupRows(ContactsContract.Groups.CONTENT_URI, selection, withCount = false)
    }

    private fun queryGroupRows(uri: android.net.Uri, selection: String, withCount: Boolean): List<ContactGroup> {
        val projection = if (withCount) {
            arrayOf(
                ContactsContract.Groups._ID,
                ContactsContract.Groups.TITLE,
                ContactsContract.Groups.SYSTEM_ID,
                ContactsContract.Groups.SUMMARY_COUNT,
            )
        } else {
            arrayOf(
                ContactsContract.Groups._ID,
                ContactsContract.Groups.TITLE,
                ContactsContract.Groups.SYSTEM_ID,
            )
        }
        val cursor = runCatching {
            context.contentResolver.query(uri, projection, selection, null, "${ContactsContract.Groups.TITLE} ASC")
        }.getOrNull() ?: return emptyList()
        val out = ArrayList<ContactGroup>()
        cursor.use {
            val idIdx = it.getColumnIndex(ContactsContract.Groups._ID)
            val titleIdx = it.getColumnIndex(ContactsContract.Groups.TITLE)
            val systemIdx = it.getColumnIndex(ContactsContract.Groups.SYSTEM_ID)
            val countIdx = if (withCount) it.getColumnIndex(ContactsContract.Groups.SUMMARY_COUNT) else -1
            if (idIdx < 0 || titleIdx < 0) return emptyList()
            while (it.moveToNext()) {
                val system = if (systemIdx >= 0) it.getString(systemIdx) else null
                if (system == "Contacts") continue
                val title = it.getString(titleIdx)?.trim().orEmpty()
                if (title.isEmpty()) continue
                val id = it.getString(idIdx) ?: continue
                val count = if (countIdx >= 0 && !it.isNull(countIdx)) it.getInt(countIdx) else 0
                out += ContactGroup(id, title, count, starred = isStarredGroup(system, title))
            }
        }
        return out
    }

    private fun isStarredGroup(system: String?, title: String): Boolean {
        val id = system?.trim()?.lowercase().orEmpty()
        val name = title.trim().lowercase()
        return id == "starred in android" || id == "starred" || name == "starred in android"
    }

    /** Apostrophes removed so Pe'er matches a search for peer. */
    private fun foldedColumn(column: String): String {
        var expr = "LOWER($column)"
        for (mark in listOf("'", "’", "ʼ", "`", "׳", "´")) {
            expr = "REPLACE($expr, '${mark.replace("'", "''")}', '')"
        }
        return expr
    }
}
