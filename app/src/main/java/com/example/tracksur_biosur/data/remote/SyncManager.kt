package com.example.tracksur_biosur.data.remote

import com.example.tracksur_biosur.domain.model.FieldReport
import com.example.tracksur_biosur.util.RunFormatter
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

enum class ServiceConnection {
    UNKNOWN,
    CHECKING,
    CONNECTED,
    DISCONNECTED
}

data class ServiceStatus(
    val service: String,
    val connection: ServiceConnection = ServiceConnection.UNKNOWN,
    val detail: String? = null
) {
    val connected: Boolean get() = connection == ServiceConnection.CONNECTED

    val label: String
        get() = when (connection) {
            ServiceConnection.UNKNOWN -> "Sin verificar"
            ServiceConnection.CHECKING -> "Verificando..."
            ServiceConnection.CONNECTED -> "Conectado"
            ServiceConnection.DISCONNECTED -> "Sin conexion"
        }
}

data class SyncOutcome(
    val registro: ServiceStatus,
    val antecedentes: ServiceStatus,
    val uploadedCount: Int,
    val registeredOperators: Int,
    val remoteReports: List<AntecedenteRemoto>,
    val remoteSummary: List<ResumenRunRemoto>,
    val message: String
)

/**
 * Orquesta la integracion entre la app y los dos microservicios.
 *
 * - Registro: valida y registra los RUN de los informes entregados.
 * - Antecedentes: sube los informes y recupera el resumen por RUN.
 */
class SyncManager(
    private val registroApi: RegistroApi = RegistroApi(),
    private val antecedentesApi: AntecedentesApi = AntecedentesApi(),
    private val settingsProvider: () -> ServerSettings = { ServerConfig.current() }
) {

    suspend fun checkStatus(): Pair<ServiceStatus, ServiceStatus> = coroutineScope {
        val registro = async { probe("Registro") { registroApi.salud() } }
        val antecedentes = async { probe("Antecedentes") { antecedentesApi.salud() } }
        registro.await() to antecedentes.await()
    }

    private suspend fun probe(name: String, call: suspend () -> Boolean): ServiceStatus =
        try {
            if (call()) {
                ServiceStatus(name, ServiceConnection.CONNECTED)
            } else {
                ServiceStatus(
                    name,
                    ServiceConnection.DISCONNECTED,
                    "El servicio respondio, pero no esta disponible"
                )
            }
        } catch (error: Exception) {
            ServiceStatus(name, ServiceConnection.DISCONNECTED, error.message)
        }

    suspend fun synchronize(reports: List<FieldReport>): SyncOutcome {
        val settings = settingsProvider()
        val (registroStatus, antecedentesStatus) = checkStatus()
        val delivered = reports.filter { !it.isDraft }

        var registeredOperators = 0
        if (registroStatus.connected) {
            val runs = delivered
                .mapNotNull { it.operatorRun }
                .map { RunFormatter.normalize(it) }
                .filter { it.isNotEmpty() }
                .distinct()

            for (run in runs) {
                try {
                    val validation = registroApi.validar(run)
                    if (validation.valido && !validation.existe) {
                        registroApi.registrar(run)
                        registeredOperators += 1
                    }
                } catch (_: Exception) {
                    // Un RUN con problemas no debe impedir sincronizar el resto.
                }
            }
        }

        var uploaded = 0
        if (antecedentesStatus.connected) {
            for (report in delivered) {
                try {
                    antecedentesApi.guardar(report, settings.deviceId)
                    uploaded += 1
                } catch (_: Exception) {
                    // El informe sigue local; se reintenta en la proxima sincronizacion.
                }
            }
        }

        val remoteReports = if (antecedentesStatus.connected) {
            runCatching { antecedentesApi.listar() }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val remoteSummary = if (antecedentesStatus.connected) {
            runCatching { antecedentesApi.resumenPorRun() }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val message = when {
            !registroStatus.connected && !antecedentesStatus.connected ->
                "Sin conexion con los microservicios. Los datos quedaron guardados localmente."
            !antecedentesStatus.connected ->
                "Registro conectado, antecedentes sin conexion. Se reintentara luego."
            uploaded == 0 && registeredOperators == 0 ->
                "Servicios conectados. No habia informes nuevos por sincronizar."
            else ->
                "Sincronizado: $uploaded informe(s) y $registeredOperators operador(es) nuevo(s)."
        }

        return SyncOutcome(
            registro = registroStatus,
            antecedentes = antecedentesStatus,
            uploadedCount = uploaded,
            registeredOperators = registeredOperators,
            remoteReports = remoteReports,
            remoteSummary = remoteSummary,
            message = message
        )
    }

    /**
     * Se ejecuta despues de guardar un informe oficial. Si los servicios no
     * estan disponibles, el informe queda igualmente guardado en Room.
     */
    suspend fun syncReportAfterSave(report: FieldReport): String {
        val settings = settingsProvider()
        var operatorDetail: String? = null
        val run = RunFormatter.normalize(report.operatorRun)

        if (run.isNotEmpty()) {
            try {
                val validation = registroApi.validar(run)
                if (validation.valido && !validation.existe) {
                    registroApi.registrar(run)
                    operatorDetail = "operador registrado"
                }
            } catch (_: Exception) {
                operatorDetail = "registro no disponible"
            }
        }

        return try {
            antecedentesApi.guardar(report, settings.deviceId)
            if (operatorDetail == null) {
                "Informe sincronizado con el servidor."
            } else {
                "Informe guardado en antecedentes ($operatorDetail)."
            }
        } catch (error: Exception) {
            "Guardado localmente. No se pudo conectar con antecedentes: ${error.message}"
        }
    }
}
