package com.example.tracksur_biosur.data.remote

import com.example.tracksur_biosur.domain.model.FieldReport
import org.json.JSONObject

/**
 * Construye el cuerpo JSON que se envia al microservicio de antecedentes.
 *
 * El clientId combina el identificador del dispositivo con el id local del
 * informe. Como el servidor hace upsert por clientId, sincronizar varias veces
 * actualiza el mismo registro en vez de duplicarlo.
 */
object AntecedentePayload {

    fun clientIdFor(localId: Int, deviceId: String): String =
        "android-$deviceId-$localId"

    fun build(report: FieldReport, deviceId: String): Map<String, Any?> = linkedMapOf(
        "clientId" to clientIdFor(report.id, deviceId),
        "categoria" to report.categoria,
        "descripcion" to report.descripcion,
        "timestamp" to report.timestamp,
        "photoPath" to report.photoPath,
        "extractedTextOcr" to report.extractedTextOcr,
        "operatorRun" to report.operatorRun,
        "equipos" to report.equipos,
        "isDraft" to report.isDraft
    )

    fun toJson(payload: Map<String, Any?>): JSONObject {
        val json = JSONObject()
        payload.forEach { (key, value) ->
            if (value == null) json.put(key, JSONObject.NULL) else json.put(key, value)
        }
        return json
    }
}
