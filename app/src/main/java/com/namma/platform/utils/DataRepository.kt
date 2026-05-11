package com.namma.platform.utils

import android.content.Context
import android.util.Log
import com.namma.platform.models.Coach
import com.namma.platform.models.Station
import com.namma.platform.models.StationTiming
import com.namma.platform.models.Train
import com.namma.platform.models.TrainArrival
import org.json.JSONObject
import java.util.Calendar

object DataRepository {

    // Cached live results per station
    private val liveCache = mutableMapOf<String, List<TrainArrival>>()
    private val cacheTime = mutableMapOf<String, Long>()
    private const val CACHE_DURATION_MS = 5 * 60 * 1000L // 5 minutes

    // Fallback static trains loaded from JSON
    private var staticTrains: List<Train> = emptyList()
    private var staticLoaded = false

    fun getStations(): List<Station> = ApiService.stations

    // Load static JSON as fallback (called once)
    fun loadData(context: Context) {
        if (staticLoaded) return
        try {
            val json = context.assets.open("train_data.json").bufferedReader().readText()
            val root = JSONObject(json)
            val trainsArr = root.getJSONArray("trains")
            val list = mutableListOf<Train>()
            for (i in 0 until trainsArr.length()) {
                val t = trainsArr.getJSONObject(i)
                val coachesArr = t.getJSONArray("coaches")
                val coaches = (0 until coachesArr.length()).map { j ->
                    val c = coachesArr.getJSONObject(j)
                    Coach(c.getString("type"), c.getString("label"), c.getInt("count"), c.getString("color"))
                }
                val timingsObj = t.getJSONObject("station_timings")
                val timings = mutableMapOf<String, StationTiming>()
                timingsObj.keys().forEach { sid ->
                    val st = timingsObj.getJSONObject(sid)
                    val daysArr = st.getJSONArray("days")
                    val days = (0 until daysArr.length()).map { d -> daysArr.getString(d) }
                    timings[sid] = StationTiming(st.getString("arrival"), st.getString("departure"), st.getInt("platform"), days)
                }
                list.add(Train(
                    trainNo = t.getString("train_no"),
                    trainName = t.getString("train_name"),
                    kannadaName = t.getString("kannada_name"),
                    from = t.getString("from"),
                    to = t.getString("to"),
                    stationTimings = timings,
                    coaches = coaches,
                    announcementKannada = t.getString("announcement_kannada")
                ))
            }
            staticTrains = list
            staticLoaded = true
        } catch (e: Exception) {
            Log.e("DataRepository", "Failed to load static data: ${e.message}")
        }
    }

    // Returns live data if cache is fresh, else fetches from API on background thread
    // Caller must run this off the main thread
    fun getUpcomingTrains(stationId: String): List<TrainArrival> {
        val now = System.currentTimeMillis()
        val cached = liveCache[stationId]
        val cachedAt = cacheTime[stationId] ?: 0L

        if (cached != null && (now - cachedAt) < CACHE_DURATION_MS) {
            Log.d("DataRepository", "Returning cached data for $stationId")
            return cached
        }

        // Try live API
        val live = ApiService.getTrainsByStation(stationId)
        return if (live.isNotEmpty()) {
            liveCache[stationId] = live
            cacheTime[stationId] = now
            Log.d("DataRepository", "Live API returned ${live.size} trains for $stationId")
            live
        } else {
            // Fallback to static JSON data
            Log.w("DataRepository", "API returned empty, falling back to static data for $stationId")
            getStaticUpcomingTrains(stationId)
        }
    }

    private fun getStaticUpcomingTrains(stationId: String): List<TrainArrival> {
        val cal = Calendar.getInstance()
        val dayNames = listOf("Sun","Mon","Tue","Wed","Thu","Fri","Sat")
        val today = dayNames[cal.get(Calendar.DAY_OF_WEEK) - 1]
        val currentTotalMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val arrivals = mutableListOf<TrainArrival>()
        staticTrains.forEach { train ->
            val timing = train.stationTimings[stationId] ?: return@forEach
            if (!timing.days.contains(today)) return@forEach
            val parts = timing.arrival.split(":")
            val arrHour = parts[0].toIntOrNull() ?: return@forEach
            val arrMin  = parts[1].toIntOrNull() ?: return@forEach
            val arrTotal = arrHour * 60 + arrMin
            var diff = arrTotal - currentTotalMin
            if (diff < -30) diff += 1440
            if (diff in -10..360) arrivals.add(TrainArrival(train, timing, diff))
        }
        return arrivals.sortedBy { it.minutesAway }.take(3)
    }

    fun getTrainByNo(trainNo: String): Train? =
        liveCache.values.flatten().find { it.train.trainNo == trainNo }?.train
            ?: staticTrains.find { it.trainNo == trainNo }

    fun getStationById(stationId: String): Station? =
        ApiService.stations.find { it.id == stationId }
}
