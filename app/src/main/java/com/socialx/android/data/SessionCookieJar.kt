package com.socialx.android.data
import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
class SessionCookieJar(context:Context):CookieJar {
 private val baseUrl=HttpUrl.get(com.socialx.android.BuildConfig.SOCIALX_API_BASE_URL)
 private val prefs=EncryptedSharedPreferences.create(context,"socialx_secure_session",MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)
 @Synchronized override fun saveFromResponse(url:HttpUrl,cookies:List<Cookie>) {
  if(url.host!=baseUrl.host)return
  val map=loadFromStore().associateBy{it.name}.toMutableMap()
  cookies.forEach{c->if(c.expiresAt<System.currentTimeMillis())map.remove(c.name) else map[c.name]=c}
  prefs.edit().putString("cookies",map.values.joinToString("\n"){it.toString()}).apply()
 }
 @Synchronized override fun loadForRequest(url:HttpUrl):List<Cookie> {
  if(url.host!=baseUrl.host)return emptyList()
  return loadFromStore().filter{it.expiresAt>=System.currentTimeMillis()&&it.matches(url)}
 }
 @Synchronized fun clear(){prefs.edit().remove("cookies").apply()}
 private fun loadFromStore():List<Cookie>=(prefs.getString("cookies","")?:"").lineSequence().mapNotNull{Cookie.parse(baseUrl,it)}.toList()
}
