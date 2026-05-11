package com.namma.platform.utils

import android.util.Log
import com.namma.platform.models.Coach
import com.namma.platform.models.Station
import com.namma.platform.models.StationTiming
import com.namma.platform.models.Train
import com.namma.platform.models.TrainArrival
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

object ApiService {

    private const val API_KEY = "4e6c5fd310mshe03bd6358aeb24ap18653bjsn563e69816997"
    private const val API_HOST = "irctc1.p.rapidapi.com"
    private const val BASE_URL = "https://irctc1.p.rapidapi.com"

    // Known Karnataka stations with their railway codes
    val stations = listOf(
        Station("YPR",  "Yesvantpur Junction",   "ಯಶವಂತಪುರ ಜಂಕ್ಷನ್"),
        Station("SBC",  "KSR Bengaluru City",     "ಕೆ.ಎಸ್.ಆರ್. ಬೆಂಗಳೂರು"),
        Station("TK",   "Tumkur",                 "ತುಮಕೂರು"),
        Station("DVG",  "Davangere",              "ದಾವಣಗೆರೆ"),
        Station("UBL",  "Hubballi Junction",      "ಹುಬ್ಬಳ್ಳಿ ಜಂಕ್ಷನ್"),
        Station("MYS",  "Mysuru Junction",        "ಮೈಸೂರು ಜಂಕ್ಷನ್"),
        Station("GR",   "Krantivira Sangolli Rayanna", "ಕ್ರಾಂತಿವೀರ ಸಂಗೊಳ್ಳಿ ರಾಯಣ್ಣ"),
        Station("BAY",  "Ballari Junction",       "ಬಳ್ಳಾರಿ ಜಂಕ್ಷನ್")
    )

    // Default coach layout used when API doesn't provide coach info
    private fun defaultCoaches(): List<Coach> = listOf(
        Coach("ENGINE", "ಇಂಜಿನ್", 1, "#FF6B35"),
        Coach("GENERAL", "ಸಾಮಾನ್ಯ", 3, "#FFD700"),
        Coach("LADIES", "ಮಹಿಳಾ", 1, "#FF69B4"),
        Coach("SLEEPER", "ಸ್ಲೀಪರ್", 4, "#4CAF50"),
        Coach("AC", "AC", 2, "#2196F3"),
        Coach("GUARD", "ಗಾರ್ಡ್", 1, "#FF6B35")
    )

    // Fetch trains arriving at a station from IRCTC API
    fun getTrainsByStation(stationCode: String): List<TrainArrival> {
        return try {
            val url = URL("$BASE_URL/api/v3/getTrainsByStation?stationCode=$stationCode")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("X-RapidAPI-Key", API_KEY)
            connection.setRequestProperty("X-RapidAPI-Host", API_HOST)
            connection.connectTimeout = 10000
            connection.readTimeout = 10000

            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                Log.e("ApiService", "HTTP error: $responseCode")
                return emptyList()
            }

            val response = connection.inputStream.bufferedReader().readText()
            connection.disconnect()

            parseTrainsByStation(response, stationCode)
        } catch (e: Exception) {
            Log.e("ApiService", "API call failed: ${e.message}")
            emptyList()
        }
    }

    private fun parseTrainsByStation(json: String, stationCode: String): List<TrainArrival> {
        val arrivals = mutableListOf<TrainArrival>()
        try {
            val root = JSONObject(json)
            if (!root.optBoolean("status", false)) return emptyList()

            val dataArr = root.optJSONArray("data") ?: return emptyList()
            val cal = Calendar.getInstance()
            val currentTotalMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

            for (i in 0 until dataArr.length()) {
                val item = dataArr.getJSONObject(i)

                val trainNo   = item.optString("train_number", "")
                val trainName = item.optString("train_name", "Unknown Train")
                val arrival   = item.optString("arrivalTime",  item.optString("arrival", "--"))
                val departure = item.optString("departureTime", item.optString("departure", "--"))
                val platform  = item.optInt("platform_number", 1)
                val from      = item.optString("from", "")
                val to        = item.optString("to", "")

                if (trainNo.isEmpty() || arrival == "--") continue

                // Calculate minutes away
                val parts = arrival.split(":")
                if (parts.size < 2) continue
                val arrHour = parts[0].toIntOrNull() ?: continue
                val arrMin  = parts[1].toIntOrNull() ?: continue
                val arrTotalMin = arrHour * 60 + arrMin
                var diff = arrTotalMin - currentTotalMin
                if (diff < -30) diff += 1440 // wrap midnight

                // Only show trains in next 6 hours
                if (diff !in -10..360) continue

                val timing = StationTiming(
                    arrival   = arrival,
                    departure = departure,
                    platform  = platform,
                    days      = listOf("Mon","Tue","Wed","Thu","Fri","Sat","Sun")
                )

                val announcement = buildKannadaAnnouncement(trainName, trainNo, platform, arrival)

                val train = Train(
                    trainNo              = trainNo,
                    trainName            = trainName,
                    kannadaName          = trainName, // API doesn't provide Kannada names
                    from                 = from,
                    to                   = to,
                    stationTimings       = mapOf(stationCode to timing),
                    coaches              = defaultCoaches(),
                    announcementKannada  = announcement
                )

                arrivals.add(TrainArrival(train, timing, diff))
            }
        } catch (e: Exception) {
            Log.e("ApiService", "Parse error: ${e.message}")
        }

        return arrivals.sortedBy { it.minutesAway }.take(3)
    }

    // Build a Kannada announcement string from available data
    private fun buildKannadaAnnouncement(
        trainName: String, trainNo: String, platform: Int, arrival: String
    ): String {
        val platformKannada = numberToKannada(platform)
        return "ಗಮನಿಸಿ! $trainName, ರೈಲು ಸಂಖ್ಯೆ $trainNo, " +
               "ನಿಲ್ದಾಣ ಸಂಖ್ಯೆ $platformKannada ರಲ್ಲಿ $arrival ಗಂಟೆಗೆ ಬರುತ್ತಿದೆ. " +
               "ಸಾಮಾನ್ಯ ಬೋಗಿಗಳು ಮುಂದೆ ಇವೆ. ದಯವಿಟ್ಟು ಹಳಿಯಿಂದ ದೂರ ನಿಲ್ಲಿ."
    }

    private fun numberToKannada(n: Int): String = when (n) {
        1 -> "ಒಂದು"; 2 -> "ಎರಡು"; 3 -> "ಮೂರು"
        4 -> "ನಾಲ್ಕು"; 5 -> "ಐದು"; 6 -> "ಆರು"
        7 -> "ಏಳು"; 8 -> "ಎಂಟು"; 9 -> "ಒಂಬತ್ತು"
        10 -> "ಹತ್ತು"; else -> n.toString()
    }
}
