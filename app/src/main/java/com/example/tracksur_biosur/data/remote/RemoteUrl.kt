package com.example.tracksur_biosur.data.remote

import java.net.URLEncoder

/**
 * Utilidades puras para construir URLs de los microservicios.
 * Se mantienen separadas para poder probarlas sin Android.
 */
object RemoteUrl {

    fun normalizeBaseUrl(raw: String?): String {
        var value = raw.orEmpty().trim()
        if (value.isEmpty()) return ""

        if (!value.startsWith("http://") && !value.startsWith("https://")) {
            value = "http://$value"
        }

        return value.trimEnd('/')
    }

    fun join(baseUrl: String, path: String): String {
        val base = normalizeBaseUrl(baseUrl)
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        return base + cleanPath
    }

    fun encodePathSegment(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    fun buildQuery(params: Map<String, String?>): String {
        val entries = params.entries.filter { !it.value.isNullOrBlank() }
        if (entries.isEmpty()) return ""

        return entries.joinToString("&") { (key, value) ->
            val encodedKey = URLEncoder.encode(key, "UTF-8")
            val encodedValue = URLEncoder.encode(value, "UTF-8")
            "$encodedKey=$encodedValue"
        }
    }
}
