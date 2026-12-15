package com.socialx.android.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Small encrypted, account-scoped cache for messaging.
 * The server remains authoritative; this database is only a local read cache.
 */
class LocalChatStore(context: Context) : SQLiteOpenHelper(context.applicationContext, "socialx_local_chat.db", null, 1) {
    private val gson = Gson()
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE conversations (user_id TEXT NOT NULL, conversation_id TEXT NOT NULL, payload TEXT NOT NULL, PRIMARY KEY(user_id, conversation_id))")
        db.execSQL("CREATE TABLE messages (user_id TEXT NOT NULL, conversation_id TEXT NOT NULL, message_id TEXT NOT NULL, created_at TEXT, payload TEXT NOT NULL, PRIMARY KEY(user_id, conversation_id, message_id))")
        db.execSQL("CREATE INDEX messages_thread_time ON messages(user_id, conversation_id, created_at)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    @Synchronized fun saveConversations(userId: String, items: List<ConversationDto>) {
        writableDatabase.beginTransaction()
        try {
            writableDatabase.delete("conversations", "user_id=?", arrayOf(userId))
            items.forEach { item ->
                val values = ContentValues().apply {
                    put("user_id", userId); put("conversation_id", item.id); put("payload", encrypt(gson.toJson(item)))
                }
                writableDatabase.insertWithOnConflict("conversations", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            writableDatabase.setTransactionSuccessful()
        } finally { writableDatabase.endTransaction() }
    }

    @Synchronized fun conversations(userId: String): List<ConversationDto> {
        val result = mutableListOf<ConversationDto>()
        readableDatabase.query("conversations", arrayOf("payload"), "user_id=?", arrayOf(userId), null, null, null).use { c ->
            while (c.moveToNext()) runCatching { gson.fromJson(decrypt(c.getString(0)), ConversationDto::class.java) }.getOrNull()?.let(result::add)
        }
        return result.sortedByDescending { it.lastMessageAt ?: it.updatedAt ?: "" }
    }

    @Synchronized fun saveMessages(userId: String, conversationId: String, items: List<MessageDto>) {
        writableDatabase.beginTransaction()
        try {
            writableDatabase.delete("messages", "user_id=? AND conversation_id=?", arrayOf(userId, conversationId))
            items.forEach { item ->
                val values = ContentValues().apply {
                    put("user_id", userId); put("conversation_id", conversationId); put("message_id", item.id)
                    put("created_at", item.createdAt); put("payload", encrypt(gson.toJson(item)))
                }
                writableDatabase.insertWithOnConflict("messages", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            writableDatabase.setTransactionSuccessful()
        } finally { writableDatabase.endTransaction() }
    }

    @Synchronized fun messages(userId: String, conversationId: String): List<MessageDto> {
        val result = mutableListOf<MessageDto>()
        readableDatabase.query("messages", arrayOf("payload"), "user_id=? AND conversation_id=?", arrayOf(userId, conversationId), null, null, "created_at ASC").use { c ->
            while (c.moveToNext()) runCatching { gson.fromJson(decrypt(c.getString(0)), MessageDto::class.java) }.getOrNull()?.let(result::add)
        }
        val now = Instant.now()
        val expired = result.filter { message ->
            val expiry = runCatching { message.expiresAt?.let(Instant::parse) }.getOrNull()
            expiry != null && !expiry.isAfter(now)
        }
        expired.forEach { removeMessage(userId, conversationId, it.id) }
        return result.filterNot { it in expired }
    }

    @Synchronized fun clearUser(userId: String) {
        writableDatabase.beginTransaction()
        try {
            writableDatabase.delete("messages", "user_id=?", arrayOf(userId))
            writableDatabase.delete("conversations", "user_id=?", arrayOf(userId))
            writableDatabase.setTransactionSuccessful()
        } finally { writableDatabase.endTransaction() }
    }

    @Synchronized fun removeMessage(userId: String, conversationId: String, messageId: String) {
        writableDatabase.delete("messages", "user_id=? AND conversation_id=? AND message_id=?", arrayOf(userId, conversationId, messageId))
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    private fun decrypt(value: String): String {
        val packed = Base64.decode(value, Base64.NO_WRAP)
        val iv = packed.copyOfRange(0, 12)
        val encrypted = packed.copyOfRange(12, packed.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(encrypted), StandardCharsets.UTF_8)
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }

    companion object { private const val KEY_ALIAS = "socialx_local_chat_cache_v1" }
}
