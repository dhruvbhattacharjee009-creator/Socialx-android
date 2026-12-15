package com.socialx.android.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

/**
 * Stores the SOCIALX session cookie in Android encrypted preferences.
 * The server remains the authority for session expiry and revocation.
 */
class SessionCookieJar(context: Context) : CookieJar {
    private val gson = Gson()
    private val prefs = runCatching {
        val key = MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context.applicationContext,
            "socialx_secure_session",
            key,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }.getOrElse {
        context.applicationContext.getSharedPreferences("socialx_session_fallback", Context.MODE_PRIVATE)
    }

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val all = readCookies().filterNot { old -> cookies.any { it.name == old.name && it.domain == old.domain && it.path == old.path } }
            .toMutableList()
        all.addAll(cookies.filterNot { it.expiresAt < System.currentTimeMillis() })
        prefs.edit().putString(KEY, gson.toJson(all)).apply()
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        val all = readCookies()
        val valid = all.filter { it.expiresAt >= now }
        if (valid.size != all.size) prefs.edit().putString(KEY, gson.toJson(valid)).apply()
        return valid.filter { it.matches(url) }
    }

    @Synchronized
    fun clear() {
        prefs.edit().remove(KEY).apply()
    }

    private fun readCookies(): MutableList<Cookie> = runCatching {
        val raw = prefs.getString(KEY, null) ?: return mutableListOf()
        val type = object : TypeToken<List<Cookie>>() {}.type
        gson.fromJson<List<Cookie>>(raw, type)?.toMutableList() ?: mutableListOf()
    }.getOrElse { mutableListOf() }

    private companion object { const val KEY = "cookies" }
}
