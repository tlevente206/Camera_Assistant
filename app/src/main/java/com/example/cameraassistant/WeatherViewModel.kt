package com.example.cameraassistant

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

// Ezeket az ikon típusokat fogja a dizájn hivatalos Android ikonokra cserélni
enum class WeatherIconType { SUN, MOON, CLOUD, RAIN, SNOW, STORM, FOG, SUNRISE, SUNSET }

data class HourlyForecast(
    val time: String,
    val temperature: String,
    val iconType: WeatherIconType,
    val isSpecial: Boolean = false
)

data class DailyForecast(
    val dayName: String,
    val maxTemp: Int,
    val minTemp: Int,
    val iconType: WeatherIconType
)

sealed interface WeatherUiState {
    object Loading : WeatherUiState
    data class Success(
        val temperature: Double,
        val condition: String,
        val hourlyForecasts: List<HourlyForecast>,
        val dailyForecasts: List<DailyForecast>
    ) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
}

class WeatherViewModel : ViewModel() {
    var weatherUiState: WeatherUiState by mutableStateOf(WeatherUiState.Loading)
        private set

    fun getLiveWeather(lat: Double, lon: Double) {
        viewModelScope.launch {
            weatherUiState = WeatherUiState.Loading
            try {
                val response = RetrofitInstance.api.getCurrentWeather(lat = lat, lon = lon)

                val conditionText = when(response.current_weather.weathercode) {
                    0 -> "Tiszta égbolt"
                    1, 2, 3 -> "Részben felhős"
                    else -> "Borús / Eső"
                }

                val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")
                val hourlyList = mutableListOf<HourlyForecast>()
                val currentDateTime = LocalDateTime.now()

                for (i in response.hourly.time.indices) {
                    val timeString = response.hourly.time[i]
                    val forecastTime = LocalDateTime.parse(timeString)

                    if (!forecastTime.isBefore(currentDateTime.minusHours(1))) {
                        val dateStr = forecastTime.toLocalDate().toString()
                        val sunriseStr = response.daily.sunrise.firstOrNull { it.startsWith(dateStr) } ?: response.daily.sunrise[0]
                        val sunsetStr = response.daily.sunset.firstOrNull { it.startsWith(dateStr) } ?: response.daily.sunset[0]

                        val sunriseTime = LocalDateTime.parse(sunriseStr, formatter)
                        val sunsetTime = LocalDateTime.parse(sunsetStr, formatter)

                        if (forecastTime.hour == sunriseTime.hour && hourlyList.none { it.time == sunriseTime.format(DateTimeFormatter.ofPattern("HH:mm")) }) {
                            hourlyList.add(HourlyForecast(time = sunriseTime.format(DateTimeFormatter.ofPattern("HH:mm")), temperature = "Napkelte", iconType = WeatherIconType.SUNRISE, isSpecial = true))
                        }

                        val isNight = forecastTime.isBefore(sunriseTime) || forecastTime.isAfter(sunsetTime)

                        val icon = when (response.hourly.weathercode[i]) {
                            0 -> if (isNight) WeatherIconType.MOON else WeatherIconType.SUN
                            1, 2, 3 -> WeatherIconType.CLOUD
                            45, 48 -> WeatherIconType.FOG
                            51, 53, 55, 61, 63, 65, 80, 81, 82 -> WeatherIconType.RAIN
                            71, 73, 75, 85, 86 -> WeatherIconType.SNOW
                            95, 96, 99 -> WeatherIconType.STORM
                            else -> if (isNight) WeatherIconType.MOON else WeatherIconType.SUN
                        }

                        hourlyList.add(HourlyForecast(time = "%02d:00".format(forecastTime.hour), temperature = "${response.hourly.temperature_2m[i].toInt()}°", iconType = icon, isSpecial = false))

                        if (forecastTime.hour == sunsetTime.hour && hourlyList.none { it.time == sunsetTime.format(DateTimeFormatter.ofPattern("HH:mm")) }) {
                            hourlyList.add(HourlyForecast(time = sunsetTime.format(DateTimeFormatter.ofPattern("HH:mm")), temperature = "Napnyugta", iconType = WeatherIconType.SUNSET, isSpecial = true))
                        }
                    }
                    if (hourlyList.size >= 30) break
                }

                val dailyList = mutableListOf<DailyForecast>()
                val today = LocalDate.now()

                for (i in response.daily.time.indices) {
                    val date = LocalDate.parse(response.daily.time[i])
                    val dayName = when (date) {
                        today -> "Ma"
                        today.plusDays(1) -> "Holnap"
                        else -> when (date.dayOfWeek) {
                            java.time.DayOfWeek.MONDAY -> "Hétfő"
                            java.time.DayOfWeek.TUESDAY -> "Kedd"
                            java.time.DayOfWeek.WEDNESDAY -> "Szerda"
                            java.time.DayOfWeek.THURSDAY -> "Csütörtök"
                            java.time.DayOfWeek.FRIDAY -> "Péntek"
                            java.time.DayOfWeek.SATURDAY -> "Szombat"
                            java.time.DayOfWeek.SUNDAY -> "Vasárnap"
                            else -> ""
                        }
                    }

                    val icon = when (response.daily.weathercode[i]) {
                        0 -> WeatherIconType.SUN
                        1, 2, 3 -> WeatherIconType.CLOUD
                        45, 48 -> WeatherIconType.FOG
                        51, 53, 55, 61, 63, 65, 80, 81, 82 -> WeatherIconType.RAIN
                        71, 73, 75, 85, 86 -> WeatherIconType.SNOW
                        95, 96, 99 -> WeatherIconType.STORM
                        else -> WeatherIconType.SUN
                    }

                    dailyList.add(DailyForecast(dayName = dayName, maxTemp = response.daily.temperature_2m_max[i].toInt(), minTemp = response.daily.temperature_2m_min[i].toInt(), iconType = icon))
                }

                weatherUiState = WeatherUiState.Success(temperature = response.current_weather.temperature, condition = conditionText, hourlyForecasts = hourlyList, dailyForecasts = dailyList)
            } catch (e: Exception) {
                weatherUiState = WeatherUiState.Error("Hiba: ${e.localizedMessage}")
            }
        }
    }
}