package com.example.tracksur_biosur.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tracksur_biosur.data.remote.ServiceConnection
import com.example.tracksur_biosur.data.remote.SyncManager
import com.example.tracksur_biosur.data.remote.weather.WeatherRepository
import com.example.tracksur_biosur.domain.model.FieldReport
import com.example.tracksur_biosur.domain.repository.FieldReportRepository
import com.example.tracksur_biosur.domain.usecase.ValidateRunUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ReportViewModel(
    private val repository: FieldReportRepository,
    private val validateRunUseCase: ValidateRunUseCase = ValidateRunUseCase(),
    private val syncManager: SyncManager? = null,
    private val weatherRepository: WeatherRepository = WeatherRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportUiState())
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    // ID del borrador en edición (0 si es un reporte nuevo desde cero)
    private var editingReportId: Int = 0

    init {
        loadReports()
    }

    private fun loadReports() {
        viewModelScope.launch {
            repository.getAllReports().collect { reports ->
                _uiState.update { currentState ->
                    currentState.copy(reports = reports)
                }
            }
        }
    }

    fun onCategoryChanged(category: String) {
        _uiState.update { it.copy(category = category) }
    }

    fun onDescriptionChanged(description: String) {
        _uiState.update { it.copy(description = description) }
    }

    fun onOperatorRunChanged(run: String) {
        if (run.isBlank()) {
            _uiState.update {
                it.copy(
                    operatorRun = run,
                    isRunValid = true,
                    runErrorMessage = null
                )
            }
            return
        }



        val result = validateRunUseCase.execute(run)
        val isValid = result is ValidateRunUseCase.Result.Success
        val errorMessage = (result as? ValidateRunUseCase.Result.Error)?.message

        _uiState.update {
            it.copy(
                operatorRun = run,
                isRunValid = isValid,
                runErrorMessage = errorMessage
            )
        }
    }

    fun onPhotoCaptured(path:String){
        _uiState.update{currentState ->
            currentState.copy(photoPath = currentState.photoPath + path)
        }
    }

    fun onPhotoRemoved(path: String) {
        _uiState.update { currentState ->
            currentState.copy(photoPath = currentState.photoPath - path)
        }
    }

    // Actualiza el texto libre de equipos de trabajo utilizados
    fun onEquiposChanged(equipos: String) {
        _uiState.update { currentState ->
            currentState.copy(equipos = equipos)
        }
    }



    // 1. Cargar borrador existente en el formulario para editarlo
    fun loadDraftForEdit(report: FieldReport) {
        editingReportId = report.id
        val path = report.photoPath?.split("|")?.filter { it.isNotBlank() } ?: emptyList()
        _uiState.update { currentState ->
            currentState.copy(
                category = report.categoria,
                description = report.descripcion,
                operatorRun = report.operatorRun ?: "",
                equipos = report.equipos.orEmpty(),
                photoPath = path,
                extractedTextOcr = report.extractedTextOcr,
                isRunValid = true,
                runErrorMessage = null
            )
        }
    }

    // 2. Limpiar el formulario para crear un reporte nuevo desde cero
    fun prepareNewReport() {
        editingReportId = 0
        _uiState.update { currentState ->
            currentState.copy(
                category = "",
                description = "",
                operatorRun = "",
                equipos = "",
                photoPath = emptyList(),
                extractedTextOcr = null,
                isRunValid = true,
                runErrorMessage = null,
                isSaveSuccess = false
            )
        }
    }

    // 3. Función unificada para guardar (Borrador u Oficial)
    fun saveReport(isDraft: Boolean) {
        val currentState = _uiState.value

        // Validación si se intenta firmar un reporte oficial
        if (!isDraft && (!currentState.isRunValid || currentState.operatorRun.isBlank())) {
            _uiState.update {
                it.copy(
                    isRunValid = false,
                    runErrorMessage = "Debe ingresar un RUN válido para firmar el reporte"
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val joinedPhotos = currentState.photoPath.joinToString("|").ifBlank { null }

            val report = FieldReport(
                id = editingReportId, // Conserva el ID existente para actualizar, o 0 para crear uno nuevo
                categoria = currentState.category,
                descripcion = currentState.description,
                timestamp = System.currentTimeMillis(),
                photoPath = joinedPhotos,
                extractedTextOcr = currentState.extractedTextOcr,
                operatorRun = currentState.operatorRun.ifBlank { null },
                equipos = currentState.equipos.trim().ifBlank { null },
                isDraft = isDraft
            )

            val savedId = repository.saveReport(report).toInt()
            val savedReport = if (report.id == 0) report.copy(id = savedId) else report

            _uiState.update { it.copy(isLoading = false) }
            prepareNewReport()

            // Los borradores se quedan solo en Room. Un informe oficial se
            // intenta enviar a los microservicios; si fallan, sigue local.
            if (!isDraft && syncManager != null && !savedReport.operatorRun.isNullOrBlank()) {
                val message = syncManager.syncReportAfterSave(savedReport)
                _uiState.update { it.copy(syncMessage = message) }
                refreshServerStatus()
            }
        }
    }

    /** Consulta el estado de los dos microservicios. */
    fun refreshServerStatus() {
        val manager = syncManager ?: return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    registroStatus = it.registroStatus.copy(connection = ServiceConnection.CHECKING),
                    antecedentesStatus = it.antecedentesStatus.copy(connection = ServiceConnection.CHECKING)
                )
            }

            val (registro, antecedentes) = manager.checkStatus()
            _uiState.update {
                it.copy(registroStatus = registro, antecedentesStatus = antecedentes)
            }
        }
    }

    /** Registra los RUN pendientes y sube los informes entregados. */
    fun synchronize() {
        val manager = syncManager ?: return
        if (_uiState.value.isSyncing) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(isSyncing = true, syncMessage = "Sincronizando informes...")
            }

            val outcome = manager.synchronize(_uiState.value.reports)

            _uiState.update {
                it.copy(
                    isSyncing = false,
                    registroStatus = outcome.registro,
                    antecedentesStatus = outcome.antecedentes,
                    remoteReports = outcome.remoteReports,
                    remoteSummary = outcome.remoteSummary,
                    syncedClientIds = outcome.remoteReports
                        .mapNotNull { remote -> remote.clientId }
                        .toSet(),
                    syncMessage = outcome.message
                )
            }
        }
    }

    // Elimina cualquier reporte seleccionado desde la lista principal
    fun deleteReport(report: FieldReport) {
        viewModelScope.launch {
            repository.deleteReport(report)
        }
    }

    /**
     * Consume la API externa de clima con Retrofit.
     * Si falla, deja el resto de la app intacto (solo muestra un error en la tarjeta).
     */
    fun loadWeather() {
        if (_uiState.value.weatherLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(weatherLoading = true, weatherError = null) }

            try {
                val info = weatherRepository.current()
                _uiState.update {
                    it.copy(weather = info, weatherLoading = false, weatherError = null)
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        weatherLoading = false,
                        weatherError = error.message ?: "No se pudo consultar el clima"
                    )
                }
            }
        }
    }


    // Asigna o limpia el reporte a visualizar en la pantalla de detalle
    fun selectReportForDetail(report: FieldReport?) {
        _uiState.update { it.copy(selectedReportForDetail = report) }
    }


}