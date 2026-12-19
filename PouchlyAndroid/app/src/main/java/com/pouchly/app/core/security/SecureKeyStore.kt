package com.pouchly.app.core.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.pouchly.app.core.config.AppConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Android Keystore-backed encrypted credential store for AI provider API keys
 * and MCP server authorization headers.
 * Never logs raw secret values.
 */
@Singleton
class SecureKeyStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    private val apiKeyPrefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            context,
            AppConfig.SECURE_KEYS_FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val mcpAuthPrefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            context,
            AppConfig.SECURE_MCP_AUTH_FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun saveApiKey(providerId: String, rawKey: String) {
        if (rawKey.isBlank()) {
            apiKeyPrefs.edit().remove(providerId).apply()
        } else {
            apiKeyPrefs.edit().putString(providerId, rawKey.trim()).apply()
        }
    }

    fun getApiKey(providerId: String): String =
        apiKeyPrefs.getString(providerId, "").orEmpty()

    fun deleteApiKey(providerId: String) {
        apiKeyPrefs.edit().remove(providerId).apply()
    }

    fun saveMcpAuthHeader(serverId: String, authHeader: String) {
        if (authHeader.isBlank()) {
            mcpAuthPrefs.edit().remove(serverId).apply()
        } else {
            mcpAuthPrefs.edit().putString(serverId, authHeader.trim()).apply()
        }
    }

    fun getMcpAuthHeader(serverId: String): String =
        mcpAuthPrefs.getString(serverId, "").orEmpty()

    fun deleteMcpAuthHeader(serverId: String) {
        mcpAuthPrefs.edit().remove(serverId).apply()
    }

    companion object {
        fun maskSecret(raw: String): String {
            val trimmed = raw.trim()
            return when {
                trimmed.isEmpty() -> "tanpa kunci"
                trimmed.length > 8 -> "${trimmed.take(4)}••••••••${trimmed.takeLast(4)}"
                else -> "••••••••"
            }
        }
    }
}
