package com.example.tracksur_biosur.data.remote.weather

import com.google.gson.annotations.SerializedName

/**
 * Modelos de la API externa de clima Open-Meteo.
 *
 * Se mantienen separados de los modelos de los microservicios para que el
 * consumo externo no interfiera con la persistencia remota propia.
 */
data class WeatherLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double
)

data class WeatherResponseDto(
    @SerializedName("latitude") val latitude: Double = 0.0,
    @SerializedName("longitude") val longitude: Double = 0.0,
    @SerializedName("current") val current: CurrentWeatherDto? = null
)

data class CurrentWeatherDto(
    @SerializedName("time") val time: String? = null,
    @SerializedName("temperature_2m") val temperature: Double = 0.0,
    @SerializedName("relative_humidity_2m") val humidity: Int = 0,
    @SerializedName("wind_speed_10m") val windSpeed: Double = 0.0,
    @SerializedName("weather_code") val weatherCode: Int = 0
)

/** Modelo de dominio que consume la interfaz. */
data class WeatherInfo(
    val locationName: String,
    val temperatureC: Double,
    val humidityPercent: Int,
    val windKmh: Double,
    val description: String,
    val emoji: String
)

/**
 * Traduce los codigos WMO de Open-Meteo a texto legible en espanol.
 * Se deja como objeto puro para poder probarlo sin red ni Android.
 */
object WeatherMapper {

    fun describe(weatherCode: Int): Pair<String, String> = when (weatherCode) {
        0 -> "Despejado" to "\u2600\uFE0F"
        1 -> "Mayormente despejado" to "\uD83C\uDF24\uFE0F"
        2 -> "Parcialmente nublado" to "\u26C5"
        3 -> "Nublado" to "\u2601\uFE0F"
        45, 48 -> "Niebla" to "\uD83C\uDF2B\uFE0F"
        51, 53, 55, 56, 57 -> "Llovizna" to "\uD83C\uDF26\uFE0F"
        61, 63, 65, 66, 67 -> "Lluvia" to "\uD83C\uDF27\uFE0F"
        71, 73, 75, 77 -> "Nieve" to "\u2744\uFE0F"
        80, 81, 82 -> "Chubascos" to "\uD83C\uDF26\uFE0F"
        85, 86 -> "Nevadas" to "\uD83C\uDF28\uFE0F"
        95, 96, 99 -> "Tormenta" to "\u26C8\uFE0F"
        else -> "Sin informacion" to "\uD83C\uDF21\uFE0F"
    }

    fun toWeatherInfo(dto: WeatherResponseDto, locationName: String): WeatherInfo {
        val current = dto.current
            ?: return WeatherInfo(
                locationName = locationName,
                temperatureC = 0.0,
                humidityPercent = 0,
                windKmh = 0.0,
                description = "Sin informacion",
                emoji = "\uD83C\uDF21\uFE0F"
            )

        val (description, emoji) = describe(current.weatherCode)

        return WeatherInfo(
            locationName = locationName,
            temperatureC = current.temperature,
            humidityPercent = current.humidity,
            windKmh = current.windSpeed,
            description = description,
            emoji = emoji
        )
    }
}
