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
    }.getOrNull()
    private val memoryOnlyCookies = mutableListOf<Cookie>()

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val all = readCookies().filterNot { old -> cookies.any { it.name == old.name && it.domain == old.domain && it.path == old.path } }
            .toMutableList()
        all.addAll(cookies.filterNot { it.expiresAt < System.currentTimeMillis() })
        if (prefs != null) prefs.edit().putString(KEY, gson.toJson(all)).apply()
        else { memoryOnlyCookies.clear(); memoryOnlyCookies.addAll(all) }
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        val all = readCookies()
        val valid = all.filter { it.expiresAt >= now }
        if (valid.size != all.size) {
            if (prefs != null) prefs.edit().putString(KEY, gson.toJson(valid)).apply()
            else { memoryOnlyCookies.clear(); memoryOnlyCookies.addAll(valid) }
        }
        return valid.filter { it.matches(url) }
    }

    @Synchronized
    fun clear() {
        prefs?.edit()?.remove(KEY)?.apply()
        memoryOnlyCookies.clear()
    }

    private fun readCookies(): MutableList<Cookie> {
        val storage = prefs ?: return memoryOnlyCookies.toMutableList()
        return runCatching {
        val raw = storage.getString(KEY, null) ?: return mutableListOf()
        val type = object : TypeToken<List<Cookie>>() {}.type
        gson.fromJson<List<Cookie>>(raw, type)?.toMutableList() ?: mutableListOf()
    }.getOrElse { mutableListOf() }
    }

    private companion object { const val KEY = "cookies" }
}
