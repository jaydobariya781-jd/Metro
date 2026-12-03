package com.example.m1

import com.example.m1.db.MetroDatabaseHelper
import kotlin.math.abs

object MetroData {
    val STATIONS = arrayOf(
        "Thaltej",
        "Doordarshan Kendra",
        "Gujarat University",
        "Commerce Six Road",
        "Stadium",
        "Old High Court",
        "Shahpur",
        "Gheekanta",
        "Kalupur",
        "Sabarmati",
        "Sabarmati Railway Station",
        "Motera Stadium",
        "Vadaj",
        "Ranip",
        "APMC",
        "Jivraj",
        "Paldi",
        "Shreyas",
        "Apparel Park",
        "Rabari Colony",
        "Nirant Cross Road",
        "Vastral Gam"
    )

    fun getActiveStations(): Array<String> {
        val dbStations = MetroDatabaseHelper.getInstance(MetroApp.instance).getActiveStationNames()
        return if (dbStations.isNotEmpty()) dbStations.toTypedArray() else STATIONS
    }

    fun calculateFare(from: String, to: String, passengers: Int, isReturn: Boolean = false): Double {
        val stations = getActiveStations()
        val fromIndex = stations.indexOf(from).coerceAtLeast(0)
        val toIndex = stations.indexOf(to).coerceAtLeast(0)
        val stops = abs(fromIndex - toIndex).coerceAtLeast(1)

        // Ahmedabad Metro fare slab: ₹10 minimum up to 2 stops, capped at ₹30
        val perPerson = when {
            stops <= 2 -> 10.0
            stops <= 5 -> 15.0
            stops <= 9 -> 20.0
            stops <= 14 -> 25.0
            else -> 30.0
        }

        val multiplier = if (isReturn) 2.0 else 1.0
        return perPerson * passengers * multiplier
    }
}
