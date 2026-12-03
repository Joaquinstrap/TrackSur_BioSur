package com.example.tracksur_biosur.data.remote.weather

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas del consumo de la API externa (Open-Meteo) con Retrofit.
 * Se prueba el mapeo de la respuesta JSON a un modelo de dominio, sin red.
 */
class WeatherMapperTest {

    private val gson = Gson()

    private val respuestaOpenMeteo = """
        {
          "latitude": -33.4489,
          "longitude": -70.6693,
          "current_units": {
            "time": "iso8601",
            "temperature_2m": "\u00b0C",
            "relative_humidity_2m": "%",
            "wind_speed_10m": "km/h"
          },
          "current": {
            "time": "2026-12-02T10:00",
            "interval": 900,
            "temperature_2m": 23.7,
            "relative_humidity_2m": 48,
            "wind_speed_10m": 12.5,
            "weather_code": 1
          }
        }
    """.trimIndent()

    @Test
    fun `mapea la respuesta real de open meteo`() {
        val dto = gson.fromJson(respuestaOpenMeteo, WeatherResponseDto::class.java)

        val info = WeatherMapper.toWeatherInfo(dto, "Santiago")

        assertEquals("Santiago", info.locationName)
        assertEquals(23.7, info.temperatureC, 0.001)
        assertEquals(48, info.humidityPercent)
        assertEquals(12.5, info.windKmh, 0.001)
        assertEquals("Mayormente despejado", info.description)
        assertEquals("\uD83C\uDF24\uFE0F", info.emoji)
    }

    @Test
    fun `traduce los codigos wmo mas usados`() {
        assertEquals("Despejado", WeatherMapper.describe(0).first)
        assertEquals("Parcialmente nublado", WeatherMapper.describe(2).first)
        assertEquals("Nublado", WeatherMapper.describe(3).first)
        assertEquals("Niebla", WeatherMapper.describe(45).first)
        assertEquals("Llovizna", WeatherMapper.describe(53).first)
        assertEquals("Lluvia", WeatherMapper.describe(63).first)
        assertEquals("Nieve", WeatherMapper.describe(75).first)
        assertEquals("Chubascos", WeatherMapper.describe(81).first)
        assertEquals("Tormenta", WeatherMapper.describe(95).first)
        assertEquals("Sin informacion", WeatherMapper.describe(123).first)
    }

    @Test
    fun `tolera una respuesta sin bloque current`() {
        val dto = gson.fromJson("""{"latitude": -33.4, "longitude": -70.6}""", WeatherResponseDto::class.java)

        val info = WeatherMapper.toWeatherInfo(dto, "Santiago")

        assertEquals(0.0, info.temperatureC, 0.001)
        assertEquals(0, info.humidityPercent)
        assertEquals(0.0, info.windKmh, 0.001)
        assertEquals("Sin informacion", info.description)
    }

    @Test
    fun `el servicio apunta a la api externa de open meteo`() {
        assertTrue(WeatherRepository.BASE_URL.startsWith("https://"))
        assertEquals("https://api.open-meteo.com/", WeatherRepository.BASE_URL)
        assertEquals(-33.4489, WeatherRepository.DEFAULT_LOCATION.latitude, 0.0001)
        assertEquals(-70.6693, WeatherRepository.DEFAULT_LOCATION.longitude, 0.0001)
    }
}
