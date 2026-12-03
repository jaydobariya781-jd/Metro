package com.example.m1.admin

import com.example.m1.MetroApp
import com.example.m1.db.MetroDatabaseHelper

/**
 * Station Manager backed by the local SQLite database (MetroDatabaseHelper).
 */
object StationManager {

    const val LINE_ALL = "ALL"
    const val LINE_BLUE = "Blue Line"
    const val LINE_RED = "Red Line"
    const val LINE_GREEN = "Green Line"

    private val db: MetroDatabaseHelper
        get() = MetroDatabaseHelper.getInstance(MetroApp.instance)

    fun getStations(query: String = "", lineFilter: String = LINE_ALL): List<StationModel> {
        return db.getStations(query, lineFilter)
    }

    fun getTotalCount(lineFilter: String = LINE_ALL): Int {
        return db.getStationCount(lineFilter, activeOnly = null)
    }

    fun getActiveCount(lineFilter: String = LINE_ALL): Int {
        return db.getStationCount(lineFilter, activeOnly = true)
    }

    fun getInactiveCount(lineFilter: String = LINE_ALL): Int {
        return db.getStationCount(lineFilter, activeOnly = false)
    }

    fun getStationById(id: String): StationModel? {
        return db.getStationById(id)
    }

    fun addStation(station: StationModel) {
        db.insertStation(station)
    }

    fun updateStation(
        id: String,
        name: String,
        code: String,
        line: String,
        type: String,
        isActive: Boolean,
        address: String? = null,
        latitude: String? = null,
        longitude: String? = null,
        hasParking: Boolean? = null,
        hasLift: Boolean? = null,
        hasEscalator: Boolean? = null,
        hasRestroom: Boolean? = null,
        hasTicketCounter: Boolean? = null
    ) {
        val existing = db.getStationById(id) ?: return
        val updated = existing.copy(
            name = name,
            code = code,
            line = line,
            type = type,
            isActive = isActive,
            address = address ?: existing.address,
            latitude = latitude ?: existing.latitude,
            longitude = longitude ?: existing.longitude,
            hasParking = hasParking ?: existing.hasParking,
            hasLift = hasLift ?: existing.hasLift,
            hasEscalator = hasEscalator ?: existing.hasEscalator,
            hasRestroom = hasRestroom ?: existing.hasRestroom,
            hasTicketCounter = hasTicketCounter ?: existing.hasTicketCounter
        )
        db.updateStation(updated)
    }

    fun renameStation(id: String, newName: String): Boolean {
        return db.renameStationAndReferences(id, newName)
    }

    fun deleteStation(id: String) {
        db.deleteStation(id)
    }
}
