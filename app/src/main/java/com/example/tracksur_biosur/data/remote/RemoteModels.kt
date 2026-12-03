package com.example.tracksur_biosur.data.remote

import com.example.tracksur_biosur.util.RunFormatter
import org.json.JSONObject

data class OperadorRemoto(
    val run: String,
    val runFormateado: String,
    val nombre: String?,
    val creadoEn: String?
)

data class ValidacionOperador(
    val valido: Boolean,
    val existe: Boolean,
    val run: String,
    val runFormateado: String?,
    val error: String?,
    val operador: OperadorRemoto?
)

data class AntecedenteRemoto(
    val id: String,
    val clientId: String?,
    val categoria: String,
    val descripcion: String,
    val timestamp: Long,
    val operatorRun: String?,
    val operatorRunFormateado: String?,
    val equipos: String?,
    val isDraft: Boolean,
    val creadoEn: String?,
    val actualizadoEn: String?
)

data class ResumenRunRemoto(
    val run: String,
    val runFormateado: String,
    val total: Int
)

internal fun JSONObject.optStringOrNull(key: String): String? {
    if (isNull(key)) return null
    val value = optString(key)
    return value.takeIf { it.isNotBlank() }
}

internal fun JSONObject.toOperadorRemoto(): OperadorRemoto {
    val run = optString("run")
    return OperadorRemoto(
        run = run,
        runFormateado = optStringOrNull("runFormateado") ?: RunFormatter.format(run),
        nombre = optStringOrNull("nombre"),
        creadoEn = optStringOrNull("creadoEn")
    )
}

internal fun JSONObject.toAntecedenteRemoto(): AntecedenteRemoto = AntecedenteRemoto(
    id = optString("id"),
    clientId = optStringOrNull("clientId"),
    categoria = optString("categoria"),
    descripcion = optString("descripcion"),
    timestamp = optLong("timestamp", 0L),
    operatorRun = optStringOrNull("operatorRun"),
    operatorRunFormateado = optStringOrNull("operatorRunFormateado"),
    equipos = optStringOrNull("equipos"),
    isDraft = optBoolean("isDraft", false),
    creadoEn = optStringOrNull("creadoEn"),
    actualizadoEn = optStringOrNull("actualizadoEn")
)

internal fun JSONObject.toResumenRunRemoto(): ResumenRunRemoto {
    val run = optString("run")
    return ResumenRunRemoto(
        run = run,
        runFormateado = optStringOrNull("runFormateado") ?: RunFormatter.format(run),
        total = optInt("total", 0)
    )
}
