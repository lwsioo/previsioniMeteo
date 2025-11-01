package com.example.meteo.model


data class WeatherResponse (
    val current_weather: CurrentWeather
)

data class CurrentWeather(
    val temperature: Double,
    val weathercode: Int
)
