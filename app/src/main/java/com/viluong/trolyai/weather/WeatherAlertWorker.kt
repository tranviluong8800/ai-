package com.viluong.trolyai.weather

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.work.*
import com.viluong.trolyai.service.AssistantForegroundService
import com.viluong.trolyai.voice.VietnameseTextNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.util.Calendar
import java.util.concurrent.TimeUnit

class WeatherAlertWorker(
    private val appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            // Tọa độ TP. Hồ Chí Minh mặc định (có thể đổi theo vị trí thực)
            val lat = inputData.getDouble("lat", 10.7769)
            val lon = inputData.getDouble("lon", 106.7009)
            val apiUrl = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&hourly=precipitation_probability,weathercode&timezone=Asia%2FHo_Chi_Minh&forecast_days=1"

            val raw = URL(apiUrl).readText()
            val hourly = JSONObject(raw).getJSONObject("hourly")
            val probs = hourly.getJSONArray("precipitation_probability")
            val codes = hourly.getJSONArray("weathercode")

            val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val targetHour = (currentHour + 2) % 24
            if (targetHour < probs.length()) {
                val rainProb = probs.getInt(targetHour)
                val weatherCode = codes.getInt(targetHour)
                val isStorm = weatherCode in listOf(95, 96, 99)
                val isRain = rainProb >= 60 || weatherCode in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82)

                if (isStorm || isRain) {
                    val condition = if (isStorm) "dông bão" else "mưa"
                    val message = VietnameseTextNormalizer.buildTwoHourWeatherAlert(
                        leadHours = 2,
                        targetHour = targetHour,
                        condition = condition
                    )
                    val intent = Intent(appContext, AssistantForegroundService::class.java).apply {
                        action = AssistantForegroundService.ACTION_SPEAK
                        putExtra(AssistantForegroundService.EXTRA_TEXT, message)
                    }
                    ContextCompat.startForegroundService(appContext, intent)
                }
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "hourly_weather_alert_work"

        fun scheduleHourlyCheck(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<WeatherAlertWorker>(1, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
