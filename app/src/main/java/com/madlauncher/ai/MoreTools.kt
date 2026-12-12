package com.madlauncher.ai

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.ContactsContract
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Tools that need a personal-data scope: contacts, photos, files, location, camera, calls/SMS, notifications.
 * Reading tools never change anything, so they don't ask per action; the scope grant is the consent.
 */
object MoreTools {
    val all: List<AgentTool> get() = listOf(FindContact, RecentPhotos, ListFolder, GetLocation, OpenCamera, CallNumber, SendSms, ShowNotification)

    private fun has(context: Context, permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    object FindContact : AgentTool {
        override val name = "find_contact"
        override val scopes = setOf(Scopes.CONTACTS)
        override val description = "Find people in the user's contacts by name. Returns names and phone numbers."
        override val params = listOf(ToolParam("name", "string", "part of the person's name"))
        override val needsConfirm = false
        override fun describe(args: JSONObject) = "Look up \"${args.str("name")}\" in contacts"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String = withContext(Dispatchers.IO) {
            val q = args.str("name").ifBlank { return@withContext "Error: name is empty" }
            if (!has(ctx.context, Manifest.permission.READ_CONTACTS)) return@withContext "Android has not given MAD access to contacts."
            val rows = mutableListOf<String>()
            ctx.context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?",
                arrayOf("%$q%"),
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC",
            )?.use { c ->
                while (c.moveToNext() && rows.size < 8) rows += c.getString(0) + ": " + c.getString(1)
            }
            if (rows.isEmpty()) "No contact matches \"$q\"." else rows.distinct().joinToString("\n")
        }
    }

    object RecentPhotos : AgentTool {
        override val name = "recent_photos"
        override val scopes = setOf(Scopes.PHOTOS)
        override val description = "List the user's most recent photos: file name, album, date and size. Does not show the pictures."
        override val params = listOf(
            ToolParam("count", "number", "how many, 1-30 (default 10)", required = false),
            ToolParam("album", "string", "only this album, e.g. Camera or Screenshots", required = false),
        )
        override val needsConfirm = false
        override fun describe(args: JSONObject) = "List recent photos"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String = withContext(Dispatchers.IO) {
            val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE
            if (!has(ctx.context, perm)) return@withContext "Android has not given MAD access to photos."
            val n = args.optInt("count", 10).coerceIn(1, 30)
            val album = args.str("album")
            val rows = mutableListOf<String>()
            val fmt = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            ctx.context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Images.Media.DISPLAY_NAME, MediaStore.Images.Media.BUCKET_DISPLAY_NAME, MediaStore.Images.Media.DATE_ADDED, MediaStore.Images.Media.SIZE),
                if (album.isBlank()) null else MediaStore.Images.Media.BUCKET_DISPLAY_NAME + " LIKE ?",
                if (album.isBlank()) null else arrayOf("%$album%"),
                MediaStore.Images.Media.DATE_ADDED + " DESC",
            )?.use { c ->
                while (c.moveToNext() && rows.size < n) {
                    rows += c.getString(0) + " · " + (c.getString(1) ?: "?") + " · " + fmt.format(Date(c.getLong(2) * 1000)) + " · " + formatBytes(c.getLong(3))
                }
            }
            if (rows.isEmpty()) "No photos found." else rows.joinToString("\n")
        }
    }

    object ListFolder : AgentTool {
        override val name = "list_folder"
        override val scopes = setOf(Scopes.FILES)
        override val description = "List the newest files in a folder of the phone's shared storage, e.g. Download or Documents."
        override val params = listOf(ToolParam("folder", "string", "folder name under shared storage, e.g. Download"))
        override val needsConfirm = false
        override fun describe(args: JSONObject) = "List the folder ${args.str("folder")}"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String = withContext(Dispatchers.IO) {
            val rel = args.str("folder").trim('/', ' ')
            if (rel.split('/').any { it == ".." }) return@withContext "Error: that folder isn't allowed."
            val dir = File(Environment.getExternalStorageDirectory(), rel)
            val files = dir.listFiles()
                ?: return@withContext "Can't read that folder. Android limits which shared files an app can see."
            if (files.isEmpty()) return@withContext "The folder is empty (or Android hides its files from MAD)."
            val fmt = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            files.sortedByDescending { it.lastModified() }.take(40).joinToString("\n") {
                (if (it.isDirectory) "[folder] " else "") + it.name + " · " + (if (it.isFile) formatBytes(it.length()) + " · " else "") + fmt.format(Date(it.lastModified()))
            }
        }
    }

    object GetLocation : AgentTool {
        override val name = "get_location"
        override val scopes = setOf(Scopes.LOCATION)
        override val description = "Read the phone's approximate location (last known, about a kilometre)."
        override val params = emptyList<ToolParam>()
        override val needsConfirm = false
        override fun describe(args: JSONObject) = "Read your approximate location"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String = withContext(Dispatchers.IO) {
            if (!has(ctx.context, Manifest.permission.ACCESS_COARSE_LOCATION)) return@withContext "Android has not given MAD access to location."
            val lm = ctx.context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val best = runCatching { lm.getProviders(true) }.getOrDefault(emptyList())
                .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
                .maxByOrNull { it.time }
                ?: return@withContext "No recent location is available. Open a maps app once so Android has a fix."
            val ageMin = (System.currentTimeMillis() - best.time) / 60_000
            String.format(Locale.US, "Approximately %.2f, %.2f (accuracy about %d m, %d min old).", best.latitude, best.longitude, best.accuracy.toInt(), ageMin)
        }
    }

    object OpenCamera : AgentTool {
        override val name = "open_camera"
        override val scopes = setOf(Scopes.CAMERA)
        override val description = "Open the camera app so the user can take a photo."
        override val params = emptyList<ToolParam>()
        override val needsConfirm = true
        override fun describe(args: JSONObject) = "Open the camera"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String =
            if (startSafely(ctx.context, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))) "Camera opened." else "No camera app found."
    }

    object CallNumber : AgentTool {
        override val name = "call_number"
        override val scopes = setOf(Scopes.PHONE_SMS)
        override val description = "Open the dialer with a number filled in. The user presses call."
        override val params = listOf(ToolParam("number", "string", "phone number"))
        override val needsConfirm = true
        override fun describe(args: JSONObject) = "Dial ${args.str("number")}"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String {
            val n = args.str("number").filter { it.isDigit() || it == '+' }
            if (n.isEmpty()) return "Error: number is empty"
            return if (startSafely(ctx.context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$n")))) "Dialer opened. The user presses call." else "No phone app found."
        }
    }

    object SendSms : AgentTool {
        override val name = "send_sms"
        override val scopes = setOf(Scopes.PHONE_SMS)
        override val description = "Open the messages app with a text written. The user presses send."
        override val params = listOf(ToolParam("number", "string", "phone number"), ToolParam("text", "string", "message text"))
        override val needsConfirm = true
        override fun describe(args: JSONObject) = "Write a text to ${args.str("number")}: ${args.str("text").take(60)}"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String {
            val n = args.str("number").filter { it.isDigit() || it == '+' }
            if (n.isEmpty()) return "Error: number is empty"
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$n")).putExtra("sms_body", args.str("text"))
            return if (startSafely(ctx.context, intent)) "Messages opened with the text. The user presses send." else "No messages app found."
        }
    }

    object ShowNotification : AgentTool {
        override val name = "show_notification"
        override val scopes = setOf(Scopes.NOTIFICATIONS)
        override val description = "Show a notification on this phone."
        override val params = listOf(ToolParam("title", "string", "short title"), ToolParam("text", "string", "body text"))
        override val needsConfirm = true
        override fun describe(args: JSONObject) = "Show the notification \"${args.str("title")}\""
        override suspend fun run(ctx: ToolContext, args: JSONObject): String {
            if (Build.VERSION.SDK_INT >= 33 && !has(ctx.context, Manifest.permission.POST_NOTIFICATIONS)) return "Android has not given MAD permission to show notifications."
            val nm = ctx.context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(CHANNEL, "AI agents", NotificationManager.IMPORTANCE_DEFAULT))
            val n = NotificationCompat.Builder(ctx.context, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(args.str("title").ifBlank { ctx.agent.name })
                .setContentText(args.str("text"))
                .setStyle(NotificationCompat.BigTextStyle().bigText(args.str("text")))
                .setAutoCancel(true)
                .build()
            nm.notify((System.currentTimeMillis() % 100000).toInt(), n)
            return "Notification shown."
        }
        private const val CHANNEL = "mad_ai_agent"
    }
}
