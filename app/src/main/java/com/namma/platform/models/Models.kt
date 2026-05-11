package com.namma.platform.models

data class Station(
    val id: String,
    val name: String,
    val kannadaName: String
)

data class Coach(
    val type: String,
    val label: String,
    val count: Int,
    val color: String
)

data class StationTiming(
    val arrival: String,
    val departure: String,
    val platform: Int,
    val days: List<String>
)

data class Train(
    val trainNo: String,
    val trainName: String,
    val kannadaName: String,
    val from: String,
    val to: String,
    val stationTimings: Map<String, StationTiming>,
    val coaches: List<Coach>,
    val announcementKannada: String
)

data class TrainArrival(
    val train: Train,
    val timing: StationTiming,
    val minutesAway: Int
)
