package com.example.tracksur_biosur.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

class ApiException(val statusCode: Int, message: String) : Exception(message)

data class ApiResponse(val statusCode: Int, val body: String) {
    fun jsonObject(): JSONObject = JSONObject(body)

    fun jsonArrayOrEmpty(): JSONArray =
        if (body.isBlank()) JSONArray() else JSONArray(body)
}

/**
 * Cliente HTTP minimo basado en HttpURLConnection y org.json.
 *
 * No agrega dependencias nuevas al proyecto. Envia la API key que comparten
 * los dos microservicios y traduce los errores HTTP a ApiException.
 */
class HttpJsonClient(
    private val apiKeyProvider: () -> String = { ServerConfig.current().apiKey },
    private val connectTimeoutMs: Int = 8_000,
    private val readTimeoutMs: Int = 15_000
) {

    suspend fun request(
        method: String,
        url: String,
        body: JSONObject? = null
    ): ApiResponse = withContext(Dispatchers.IO) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            useCaches = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-Api-Key", apiKeyProvider())
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }

        try {
            if (body != null) {
                connection.outputStream.use { stream ->
                    stream.write(body.toString().toByteArray(Charsets.UTF_8))
                }
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

            if (status !in 200..299) {
                val message = runCatching { JSONObject(text).optString("error") }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: "Error HTTP $status"
                throw ApiException(status, message)
            }

            ApiResponse(status, text)
        } finally {
            connection.disconnect()
        }
    }

    suspend fun get(url: String): ApiResponse = request("GET", url)

    suspend fun post(url: String, body: JSONObject): ApiResponse = request("POST", url, body)

    suspend fun put(url: String, body: JSONObject): ApiResponse = request("PUT", url, body)

    suspend fun delete(url: String): ApiResponse = request("DELETE", url)
}
