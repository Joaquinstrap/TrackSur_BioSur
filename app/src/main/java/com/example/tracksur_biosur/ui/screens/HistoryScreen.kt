package com.example.tracksur_biosur.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tracksur_biosur.data.remote.ServerConfig
import com.example.tracksur_biosur.domain.model.FieldReport
import com.example.tracksur_biosur.domain.usecase.RunReportGroup
import com.example.tracksur_biosur.domain.usecase.SummarizeReportsByRunUseCase
import com.example.tracksur_biosur.ui.components.ServerConfigDialog
import com.example.tracksur_biosur.ui.viewmodel.ReportViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: ReportViewModel,
    onNavigateToRegistry: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // RUN actualmente desplegado en el reporte de empleados (null = ninguno).
    var expandedRun by remember { mutableStateOf<String?>(null) }
    var showServerConfig by remember { mutableStateOf(false) }

    // Los borradores no se muestran en el historial.
    val submittedReports = remember(uiState.reports) {
        uiState.reports.filter { !it.isDraft }
    }

    // Reporte de empleados: conteo de informes entregados por RUN.
    val summarizeReportsByRun = remember { SummarizeReportsByRunUseCase() }
    val runGroups = remember(submittedReports) {
        summarizeReportsByRun.execute(submittedReports)
    }

    // Ids locales que ya existen en el microservicio de antecedentes.
    val deviceId = remember { ServerConfig.current().deviceId }
    val syncedLocalIds = remember(uiState.syncedClientIds, deviceId) {
        val prefix = "android-$deviceId-"
        uiState.syncedClientIds
            .filter { it.startsWith(prefix) }
            .mapNotNull { it.removePrefix(prefix).toIntOrNull() }
            .toSet()
    }

    val snackbarHostState = remember { SnackbarHostState() }

    // Al abrir Historial se sincroniza automaticamente con los microservicios.
    // synchronize() ya verifica el estado de ambos servicios antes de enviar.
    LaunchedEffect(Unit) {
        viewModel.synchronize()
    }

    // Muestra el resultado de la sincronizacion sin necesidad del panel.
    LaunchedEffect(uiState.syncMessage) {
        val message = uiState.syncMessage
        if (!message.isNullOrBlank() && message != "Sincronizando informes...") {
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Historial de antecedentes",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1C1D1F)
                        )
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFF7F9FC)),
                actions = {
                    if (uiState.isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(20.dp)
                                .padding(end = 12.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF1B5E20)
                        )
                    } else {
                        IconButton(onClick = { viewModel.synchronize() }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Sincronizar ahora",
                                tint = Color(0xFF1B5E20)
                            )
                        }
                    }
                    IconButton(onClick = { showServerConfig = true }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Configurar servidores",
                            tint = Color(0xFF1B5E20)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF2D3B2D),
                contentColor = Color.White
            ) {
                NavigationBarItem(
                    selected = false,
                    onClick = onNavigateToRegistry,
                    icon = { Icon(Icons.Default.Home, contentDescription = "Inicio", tint = Color.LightGray) },
                    label = { Text("Inicio", color = Color.LightGray) }
                )
                NavigationBarItem(
                    selected = true,
                    onClick = { /* Ya estamos en Historial */ },
                    icon = { Icon(Icons.Default.Star, contentDescription = "Historial", tint = Color.White) },
                    label = { Text("Historial", color = Color.White) }
                )
            }
        },
        containerColor = Color(0xFFF7F9FC)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(modifier = Modifier.height(8.dp)) }

            if (uiState.isSyncing) {
                item {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFF1B5E20)
                    )
                }
            }

            // ---------- Reporte de empleados (por RUN) ----------
            item {
                Text(
                    text = "Reporte de empleados",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B5E20)
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Informes enviados, agrupados por RUN",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
                )
            }

            if (runGroups.isEmpty()) {
                item {
                    Text(
                        text = "Aún no hay informes firmados con RUN.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                items(runGroups, key = { it.run }) { group ->
                    EmployeeRunCard(
                        group = group,
                        expanded = expandedRun == group.run,
                        onToggle = {
                            expandedRun = if (expandedRun == group.run) null else group.run
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }

            // ---------- Historial completo ----------
            item {
                Text(
                    text = "Todos los informes",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B5E20)
                    )
                )
            }

            if (submittedReports.isEmpty()) {
                item {
                    Text(
                        text = "No hay registros en el historial.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                items(submittedReports, key = { it.id }) { report ->
                    HistoryItemCard(
                        report = report,
                        synced = report.id in syncedLocalIds
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showServerConfig) {
        ServerConfigDialog(
            registroUrl = ServerConfig.current().registroBaseUrl,
            antecedentesUrl = ServerConfig.current().antecedentesBaseUrl,
            onDismiss = { showServerConfig = false },
            onSave = { registro, antecedentes ->
                ServerConfig.save(context, registro, antecedentes)
                showServerConfig = false
                viewModel.refreshServerStatus()
            }
        )
    }
}

@Composable
private fun EmployeeRunCard(
    group: RunReportGroup,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val countText = if (group.reports.size == 1) {
        "1 informe enviado"
    } else {
        "${group.reports.size} informes enviados"
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RUN: ${group.displayRun}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B5E20)
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF37474F))
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Contraer lista" else "Desplegar lista",
                    tint = Color(0xFF2D3B2D)
                )
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(12.dp))
                group.reports.forEach { report ->
                    HistoryItemCard(report = report)
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun HistoryItemCard(report: FieldReport, synced: Boolean = false) {
    val formattedDate = remember(report.timestamp) {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(java.util.Date(report.timestamp))
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "- ${report.categoria.ifBlank { "Sin Asunto" }}",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1B5E20)
                )
            )

            if (report.descripcion.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = report.descripcion,
                    style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF37474F))
                )
            }

            if (!report.equipos.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Equipos: ${report.equipos}",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF546E7A))
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                )

                Text(
                    text = if (report.isDraft) "Borrador" else "Firmado (RUN: ${report.operatorRun})",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (report.isDraft) Color(0xFFE65100) else Color(0xFF2E7D32)
                    )
                )
            }

            if (synced) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "\u2022 Sincronizado con el servidor",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF1B5E20),
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
    }
}
