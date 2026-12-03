package com.example.tracksur_biosur.data.remote.weather

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * RetrofitService de la API externa de clima (Open-Meteo).
 *
 * Es independiente de los microservicios propios: si la API externa falla,
 * la app y la sincronizacion con los servicios siguen funcionando igual.
 *
 * Documentacion: https://open-meteo.com/en/docs
 */
interface RetrofitWeatherService {

    @GET("v1/forecast")
    suspend fun currentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String =
            "temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code",
        @Query("timezone") timezone: String = "auto"
    ): WeatherResponseDto
}
