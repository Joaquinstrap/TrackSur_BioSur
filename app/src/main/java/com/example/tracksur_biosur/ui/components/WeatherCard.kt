package com.example.tracksur_biosur.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tracksur_biosur.data.remote.weather.WeatherInfo

/**
 * Tarjeta que muestra el clima obtenido de la API externa (Open-Meteo)
 * consumida mediante Retrofit. No depende de los microservicios propios.
 */
@Composable
fun WeatherCard(
    weather: WeatherInfo?,
    loading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color(0xFFE3F2FD)),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Clima en terreno",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0D47A1)
                        )
                    )
                    Text(
                        text = "API externa Open-Meteo consumida con Retrofit",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF546E7A))
                    )
                }
                TextButton(onClick = onRefresh, enabled = !loading) {
                    Text("Actualizar", color = Color(0xFF0D47A1))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            when {
                loading -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF0D47A1)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Consultando el clima...",
                            style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF37474F))
                        )
                    }
                }

                error != null -> {
                    Text(
                        text = "No se pudo cargar el clima: $error",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFB71C1C))
                    )
                }

                weather != null -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = weather.emoji, fontSize = 34.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = String.format("%.1f°C", weather.temperatureC),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0D47A1)
                                )
                            )
                            Text(
                                text = weather.description,
                                style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF37474F))
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Humedad ${weather.humidityPercent}%  ·  Viento ${String.format("%.1f", weather.windKmh)} km/h",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF546E7A))
                    )
                    Text(
                        text = "Ubicacion: ${weather.locationName}",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF78909C))
                    )
                }

                else -> {
                    Text(
                        text = "Sin datos de clima por ahora.",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF546E7A))
                    )
                }
            }
        }
    }
}
