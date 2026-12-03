package com.example.tracksur_biosur.ui.viewmodel

import com.example.tracksur_biosur.data.remote.AntecedenteRemoto
import com.example.tracksur_biosur.data.remote.ResumenRunRemoto
import com.example.tracksur_biosur.data.remote.ServiceStatus
import com.example.tracksur_biosur.data.remote.weather.WeatherInfo
import com.example.tracksur_biosur.domain.model.FieldReport

data class ReportUiState(
    val reports: List<FieldReport> = emptyList(),
    val category: String = "",
    val description: String = "",
    val operatorRun: String = "",
    val equipos: String = "",
    val photoPath: List<String> = emptyList(),
    val extractedTextOcr: String? = null,
    val isRunValid: Boolean = true,
    val runErrorMessage: String? = null,
    val isLoading: Boolean = false,
    val isSaveSuccess: Boolean = false,
    val selectedReportForDetail: FieldReport? = null,

    // Integracion con los microservicios
    val registroStatus: ServiceStatus = ServiceStatus("Registro"),
    val antecedentesStatus: ServiceStatus = ServiceStatus("Antecedentes"),
    val isSyncing: Boolean = false,
    val syncMessage: String? = null,
    val remoteReports: List<AntecedenteRemoto> = emptyList(),
    val remoteSummary: List<ResumenRunRemoto> = emptyList(),
    val syncedClientIds: Set<String> = emptySet(),

    // API externa (clima) consumida con Retrofit
    val weather: WeatherInfo? = null,
    val weatherLoading: Boolean = false,
    val weatherError: String? = null
)
