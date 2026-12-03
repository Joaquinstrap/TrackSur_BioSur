package com.example.tracksur_biosur.data.remote.weather

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Repositorio de la API externa de clima.
 *
 * Construye el cliente Retrofit y entrega un modelo de dominio listo para la
 * interfaz. La ubicacion por defecto es Santiago, Chile; se puede cambiar sin
 * afectar a Room ni a los microservicios.
 */
class WeatherRepository(
    private val service: RetrofitWeatherService = createService(),
    private val location: WeatherLocation = DEFAULT_LOCATION
) {

    suspend fun current(): WeatherInfo {
        val response = service.currentWeather(
            latitude = location.latitude,
            longitude = location.longitude
        )
        return WeatherMapper.toWeatherInfo(response, location.name)
    }

    companion object {
        const val BASE_URL = "https://api.open-meteo.com/"

        val DEFAULT_LOCATION = WeatherLocation(
            name = "Santiago",
            latitude = -33.4489,
            longitude = -70.6693
        )

        fun createService(): RetrofitWeatherService =
            Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(RetrofitWeatherService::class.java)
    }
}
