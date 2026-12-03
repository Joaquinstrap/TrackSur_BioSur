package com.example.tracksur_biosur.data.remote

import com.example.tracksur_biosur.domain.model.FieldReport
import org.json.JSONArray

/**
 * Cliente del microservicio de antecedentes (puerto 3002).
 * Almacena los informes de terreno y entrega el resumen por RUN.
 */
class AntecedentesApi(
    private val client: HttpJsonClient = HttpJsonClient(),
    private val baseUrlProvider: () -> String = { ServerConfig.current().antecedentesBaseUrl }
) {

    suspend fun salud(): Boolean {
        val response = client.get(RemoteUrl.join(baseUrlProvider(), "/salud"))
        return response.jsonObject().optString("estado") == "ok"
    }

    suspend fun listar(run: String? = null): List<AntecedenteRemoto> {
        val query = RemoteUrl.buildQuery(mapOf("run" to run))
        val path = if (query.isBlank()) "/antecedentes" else "/antecedentes?$query"
        val json = client.get(RemoteUrl.join(baseUrlProvider(), path)).jsonObject()
        val array = json.optJSONArray("antecedentes") ?: JSONArray()

        return (0 until array.length()).map { index ->
            array.getJSONObject(index).toAntecedenteRemoto()
        }
    }

    suspend fun resumenPorRun(): List<ResumenRunRemoto> {
        val json = client.get(
            RemoteUrl.join(baseUrlProvider(), "/antecedentes/resumen/por-run")
        ).jsonObject()
        val array = json.optJSONArray("resumen") ?: JSONArray()

        return (0 until array.length()).map { index ->
            array.getJSONObject(index).toResumenRunRemoto()
        }
    }

    suspend fun guardar(report: FieldReport, deviceId: String): AntecedenteRemoto {
        val payload = AntecedentePayload.build(report, deviceId)
        val json = client.post(
            RemoteUrl.join(baseUrlProvider(), "/antecedentes"),
            AntecedentePayload.toJson(payload)
        ).jsonObject()

        val record = json.optJSONObject("antecedente") ?: json
        return record.toAntecedenteRemoto()
    }
}
