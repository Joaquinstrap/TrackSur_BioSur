package com.example.tracksur_biosur.data.remote

import org.json.JSONArray
import org.json.JSONObject

/**
 * Cliente del microservicio de registro (puerto 3001).
 * Registra y valida operadores por RUN.
 */
class RegistroApi(
    private val client: HttpJsonClient = HttpJsonClient(),
    private val baseUrlProvider: () -> String = { ServerConfig.current().registroBaseUrl }
) {

    suspend fun salud(): Boolean {
        val response = client.get(RemoteUrl.join(baseUrlProvider(), "/salud"))
        return response.jsonObject().optString("estado") == "ok"
    }

    suspend fun listar(): List<OperadorRemoto> {
        val json = client.get(RemoteUrl.join(baseUrlProvider(), "/operadores")).jsonObject()
        val array = json.optJSONArray("operadores") ?: JSONArray()
        return (0 until array.length()).map { index ->
            array.getJSONObject(index).toOperadorRemoto()
        }
    }

    suspend fun validar(run: String): ValidacionOperador {
        val body = JSONObject().put("run", run)
        val json = client.post(
            RemoteUrl.join(baseUrlProvider(), "/operadores/validar"),
            body
        ).jsonObject()

        return ValidacionOperador(
            valido = json.optBoolean("valido", false),
            existe = json.optBoolean("existe", false),
            run = json.optString("run"),
            runFormateado = json.optStringOrNull("runFormateado"),
            error = json.optStringOrNull("error"),
            operador = json.optJSONObject("operador")?.toOperadorRemoto()
        )
    }

    suspend fun registrar(run: String, nombre: String? = null): OperadorRemoto {
        val body = JSONObject().put("run", run)
        if (!nombre.isNullOrBlank()) body.put("nombre", nombre)

        return client.post(RemoteUrl.join(baseUrlProvider(), "/operadores"), body)
            .jsonObject()
            .toOperadorRemoto()
    }
}
