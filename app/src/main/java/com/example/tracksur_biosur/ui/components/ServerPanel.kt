package com.example.tracksur_biosur.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.tracksur_biosur.data.remote.ServiceConnection
import com.example.tracksur_biosur.data.remote.ServiceStatus
import com.example.tracksur_biosur.ui.viewmodel.ReportUiState

@Composable
fun ServerPanel(
    uiState: ReportUiState,
    onRefresh: () -> Unit,
    onSync: () -> Unit,
    onConfigure: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = androidx.compose.material3.CardDefaults.elevatedCardColors(
            containerColor = Color(0xFFEDF7EE)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Microservicios",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B5E20)
                        )
                    )
                    Text(
                        text = "Back-end conectado por la red local",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF546E7A))
                    )
                }
                TextButton(onClick = onConfigure) {
                    Text("Configurar", color = Color(0xFF1B5E20))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            ServiceStatusRow(uiState.registroStatus)
            Spacer(modifier = Modifier.height(6.dp))
            ServiceStatusRow(uiState.antecedentesStatus)

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRefresh,
                    modifier = Modifier.weight(1f),
                    enabled = !uiState.isSyncing
                ) {
                    Text("Verificar")
                }

                Button(
                    onClick = onSync,
                    modifier = Modifier.weight(1.4f),
                    enabled = !uiState.isSyncing,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20))
                ) {
                    if (uiState.isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sincronizando")
                    } else {
                        Text("Sincronizar")
                    }
                }
            }

            uiState.syncMessage?.let { message ->
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF37474F))
                )
            }

            if (uiState.remoteSummary.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Color(0xFFC8E6C9))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Datos en el servidor",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B5E20)
                    )
                )
                uiState.remoteSummary.take(4).forEach { resumen ->
                    Text(
                        text = "\u2022 ${resumen.runFormateado}: ${resumen.total} informe(s)",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF37474F))
                    )
                }
                Text(
                    text = "Total remoto: ${uiState.remoteReports.size} antecedente(s)",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF546E7A))
                )
            }
        }
    }
}

@Composable
private fun ServiceStatusRow(status: ServiceStatus) {
    val dotColor = when (status.connection) {
        ServiceConnection.CONNECTED -> Color(0xFF2E7D32)
        ServiceConnection.CHECKING -> Color(0xFFF9A825)
        ServiceConnection.UNKNOWN -> Color(0xFF9E9E9E)
        ServiceConnection.DISCONNECTED -> Color(0xFFC62828)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(dotColor, CircleShape)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = status.service,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF212121))
        )
        Text(
            text = status.label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                color = dotColor
            )
        )
    }
}

@Composable
fun ServerConfigDialog(
    registroUrl: String,
    antecedentesUrl: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var registro by remember { mutableStateOf(registroUrl) }
    var antecedentes by remember { mutableStateOf(antecedentesUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Configurar servidores",
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
        },
        text = {
            Column {
                Text(
                    text = "Escribe la IP del PC que ejecuta los microservicios. " +
                        "El celular debe estar en la misma WiFi.",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF37474F))
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = registro,
                    onValueChange = { registro = it },
                    label = { Text("Registro (puerto 3001)") },
                    placeholder = { Text("http://192.168.18.91:3001") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = antecedentes,
                    onValueChange = { antecedentes = it },
                    label = { Text("Antecedentes (puerto 3002)") },
                    placeholder = { Text("http://192.168.18.91:3002") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Tambien puedes escribir solo la IP y el puerto. " +
                        "La app agrega http:// automaticamente.",
                    style = MaterialTheme.typography.labelSmall.copy(color = Color.Gray)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(registro, antecedentes) }) {
                Text("Guardar", color = Color(0xFF1B5E20), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = Color.Gray)
            }
        },
        shape = RoundedCornerShape(16.dp),
        containerColor = Color.White
    )
}
