package com.example.m1

import com.example.m1.admin.StationManager
import com.example.m1.admin.StationModel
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
        if (passengers <= 0) return 0.0
        val dbStations = MetroDatabaseHelper.getInstance(MetroApp.instance).getStations()
        if (dbStations.isNotEmpty()) {
            return calculateFareForStations(dbStations, from, to, passengers, isReturn)
        }
        val stops = calculateFallbackStops(STATIONS, from, to)
        return fareFromStops(stops, passengers, isReturn)
    }

    internal fun calculateFareForStations(
        allStations: List<StationModel>,
        from: String,
        to: String,
        passengers: Int,
        isReturn: Boolean = false
    ): Double {
        if (passengers <= 0) return 0.0
        val stops = calculateStops(allStations, from, to)
        return fareFromStops(stops, passengers, isReturn)
    }

    internal fun calculateStops(
        allStations: List<StationModel>,
        from: String,
        to: String
    ): Int {
        val active = allStations.filter { it.isActive }
        if (active.isEmpty()) return 1

        val fromStation = active.firstOrNull { it.name.equals(from.trim(), ignoreCase = true) }
        val toStation = active.firstOrNull { it.name.equals(to.trim(), ignoreCase = true) }
        if (fromStation == null || toStation == null) {
            return calculateFallbackStops(active.map { it.name }.toTypedArray(), from, to)
        }
        if (fromStation.id == toStation.id || fromStation.name.equals(toStation.name, ignoreCase = true)) {
            return 1
        }

        val interchange = active.firstOrNull {
            it.id == "ST-12" || it.name.equals("Old High Court", ignoreCase = true)
        }

        val blueLine = active.filter { it.line.equals(StationManager.LINE_BLUE, ignoreCase = true) }
        val redLine = buildRedCorridorWithInterchange(active, interchange)
        val greenLine = active.filter { it.line.equals(StationManager.LINE_GREEN, ignoreCase = true) }

        val corridors = listOf(blueLine, redLine, greenLine)
        val sameCorridorStops = corridors.mapNotNull { line ->
            val fromIdx = line.indexOfFirst { it.id == fromStation.id }
            val toIdx = line.indexOfFirst { it.id == toStation.id }
            if (fromIdx >= 0 && toIdx >= 0) abs(fromIdx - toIdx) else null
        }.minOrNull()

        if (sameCorridorStops != null) {
            return sameCorridorStops.coerceAtLeast(1)
        }

        // Cross-line route via Old High Court interchange (Blue <-> Red) and Phase 2 Green extension
        val blueIdxFrom = blueLine.indexOfFirst { it.id == fromStation.id }
        val blueIdxTo = blueLine.indexOfFirst { it.id == toStation.id }
        val redIdxFrom = redLine.indexOfFirst { it.id == fromStation.id }
        val redIdxTo = redLine.indexOfFirst { it.id == toStation.id }
        val greenIdxFrom = greenLine.indexOfFirst { it.id == fromStation.id }
        val greenIdxTo = greenLine.indexOfFirst { it.id == toStation.id }

        val blueOhc = if (interchange != null) blueLine.indexOfFirst { it.id == interchange.id } else -1
        val redOhc = if (interchange != null) redLine.indexOfFirst { it.id == interchange.id } else -1

        val totalStops = when {
            // Blue <-> Red through Old High Court interchange
            blueIdxFrom >= 0 && redIdxTo >= 0 && blueOhc >= 0 && redOhc >= 0 ->
                abs(blueIdxFrom - blueOhc) + abs(redIdxTo - redOhc)

            redIdxFrom >= 0 && blueIdxTo >= 0 && blueOhc >= 0 && redOhc >= 0 ->
                abs(redIdxFrom - redOhc) + abs(blueIdxTo - blueOhc)

            // Red <-> Green via north end of Red corridor
            redIdxFrom >= 0 && greenIdxTo >= 0 ->
                (redLine.lastIndex - redIdxFrom).coerceAtLeast(0) + 1 + greenIdxTo

            greenIdxFrom >= 0 && redIdxTo >= 0 ->
                greenIdxFrom + 1 + (redLine.lastIndex - redIdxTo).coerceAtLeast(0)

            // Blue <-> Green via Old High Court -> north Red corridor -> Green
            blueIdxFrom >= 0 && greenIdxTo >= 0 && blueOhc >= 0 && redOhc >= 0 ->
                abs(blueIdxFrom - blueOhc) + (redLine.lastIndex - redOhc).coerceAtLeast(0) + 1 + greenIdxTo

            greenIdxFrom >= 0 && blueIdxTo >= 0 && blueOhc >= 0 && redOhc >= 0 ->
                greenIdxFrom + 1 + (redLine.lastIndex - redOhc).coerceAtLeast(0) + abs(blueIdxTo - blueOhc)

            else -> calculateFallbackStops(active.map { it.name }.toTypedArray(), from, to)
        }

        return totalStops.coerceAtLeast(1)
    }

    private fun buildRedCorridorWithInterchange(
        activeStations: List<StationModel>,
        interchange: StationModel?
    ): List<StationModel> {
        val redStations = activeStations
            .filter { it.line.equals(StationManager.LINE_RED, ignoreCase = true) }
            .toMutableList()

        if (interchange != null && redStations.none { it.id == interchange.id }) {
            val gandhigramIdx = redStations.indexOfFirst {
                it.id == "ST-28" || it.name.equals("Gandhigram", ignoreCase = true)
            }
            val usmanpuraIdx = redStations.indexOfFirst {
                it.id == "ST-29" || it.name.equals("Usmanpura", ignoreCase = true)
            }
            val insertIdx = when {
                gandhigramIdx >= 0 -> gandhigramIdx + 1
                usmanpuraIdx >= 0 -> usmanpuraIdx
                else -> redStations.size / 2
            }
            redStations.add(insertIdx.coerceIn(0, redStations.size), interchange)
        }
        return redStations
    }

    private fun calculateFallbackStops(stations: Array<String>, from: String, to: String): Int {
        val fromIndex = stations.indexOfFirst { it.equals(from.trim(), ignoreCase = true) }.coerceAtLeast(0)
        val toIndex = stations.indexOfFirst { it.equals(to.trim(), ignoreCase = true) }.coerceAtLeast(0)
        return abs(fromIndex - toIndex).coerceAtLeast(1)
    }

    private fun fareFromStops(stops: Int, passengers: Int, isReturn: Boolean): Double {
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
