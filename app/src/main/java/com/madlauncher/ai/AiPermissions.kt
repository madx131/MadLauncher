package com.madlauncher.ai

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager

/** SharedPreferences-backed [KeyValueStore] for agent grants. */
private class PrefsStore(private val prefs: SharedPreferences) : KeyValueStore {
    override fun get(key: String): String? = prefs.getString(key, null)
    override fun put(key: String, value: String) { prefs.edit().putString(key, value).apply() }
    override fun remove(key: String) { prefs.edit().remove(key).apply() }
}

/** App-side access to per-agent grants and Android runtime permissions. */
object AiPermissions {
    private const val PREFS = "mad_ai_perms"

    fun store(context: Context): GrantStore =
        GrantStore(PrefsStore(context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)))

    fun grants(context: Context, agentId: String): PermissionGrants = store(context).load(agentId)

    /** Android permissions the scope needs that MAD does not hold right now. */
    fun missingAndroid(context: Context, scopeId: String): List<String> =
        Scopes.androidPermissions(scopeId, Build.VERSION.SDK_INT).filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
}
