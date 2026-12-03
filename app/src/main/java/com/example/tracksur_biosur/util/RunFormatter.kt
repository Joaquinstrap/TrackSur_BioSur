package com.example.tracksur_biosur.util

import java.util.Locale

/**
 * Normaliza y formatea RUN chilenos.
 *
 * Se usa tanto en la UI como en la capa de red para que el identificador
 * enviado a los microservicios sea siempre el mismo.
 */
object RunFormatter {
    private val separators = Regex("[.\\-\\s]")

    fun normalize(raw: String?): String =
        raw.orEmpty().trim().uppercase(Locale.ROOT).replace(separators, "")

    fun format(raw: String?): String {
        val run = normalize(raw)
        if (run.length < 2) return run

        val body = run.dropLast(1)
        val dv = run.takeLast(1)
        val grouped = body.reversed().chunked(3).reversed().joinToString(".") { it.reversed() }
        return "$grouped-$dv"
    }
}
