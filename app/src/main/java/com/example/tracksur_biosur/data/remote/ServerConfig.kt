package com.example.tracksur_biosur.data.remote

import android.content.Context
import java.util.UUID

data class ServerSettings(
    val registroBaseUrl: String,
    val antecedentesBaseUrl: String,
    val deviceId: String,
    val apiKey: String
)

/**
 * Configuracion de los dos microservicios.
 *
 * La URL se puede cambiar desde la app (Historial -> Servidores -> Configurar)
 * sin recompilar. El deviceId permite que el clientId de cada informe sea
 * unico y estable entre sincronizaciones.
 */
object ServerConfig {
    const val DEFAULT_API_KEY = "biorsur-demo-key"
    const val DEFAULT_REGISTRO_URL = "http://192.168.18.91:3001"
    const val DEFAULT_ANTECEDENTES_URL = "http://192.168.18.91:3002"

    private const val PREFS_NAME = "bitacora_server_settings"
    private const val KEY_REGISTRO = "registro_url"
    private const val KEY_ANTECEDENTES = "antecedentes_url"
    private const val KEY_DEVICE = "device_id"
    private const val KEY_API = "api_key"

    @Volatile
    private var settings = ServerSettings(
        registroBaseUrl = DEFAULT_REGISTRO_URL,
        antecedentesBaseUrl = DEFAULT_ANTECEDENTES_URL,
        deviceId = "",
        apiKey = DEFAULT_API_KEY
    )

    fun init(context: Context) {
        val prefs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        var deviceId = prefs.getString(KEY_DEVICE, null).orEmpty()
        if (deviceId.isBlank()) {
            deviceId = UUID.randomUUID().toString()
            prefs.edit().putString(KEY_DEVICE, deviceId).apply()
        }

        settings = ServerSettings(
            registroBaseUrl = prefs.getString(KEY_REGISTRO, null)
                ?.takeIf { it.isNotBlank() }
                ?: DEFAULT_REGISTRO_URL,
            antecedentesBaseUrl = prefs.getString(KEY_ANTECEDENTES, null)
                ?.takeIf { it.isNotBlank() }
                ?: DEFAULT_ANTECEDENTES_URL,
            deviceId = deviceId,
            apiKey = prefs.getString(KEY_API, null)
                ?.takeIf { it.isNotBlank() }
                ?: DEFAULT_API_KEY
        )
    }

    fun current(): ServerSettings = settings

    fun save(
        context: Context,
        registroUrl: String,
        antecedentesUrl: String,
        apiKey: String = settings.apiKey
    ): ServerSettings {
        val updated = settings.copy(
            registroBaseUrl = RemoteUrl.normalizeBaseUrl(registroUrl)
                .ifBlank { DEFAULT_REGISTRO_URL },
            antecedentesBaseUrl = RemoteUrl.normalizeBaseUrl(antecedentesUrl)
                .ifBlank { DEFAULT_ANTECEDENTES_URL },
            apiKey = apiKey.trim().ifBlank { DEFAULT_API_KEY }
        )

        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_REGISTRO, updated.registroBaseUrl)
            .putString(KEY_ANTECEDENTES, updated.antecedentesBaseUrl)
            .putString(KEY_API, updated.apiKey)
            .apply()

        settings = updated
        return updated
    }
}
