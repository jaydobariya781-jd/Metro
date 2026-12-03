package com.example.m1.admin

data class StationModel(
    val id: String,
    var name: String,
    var code: String,
    var line: String,     // "Blue Line", "Red Line", "Green Line"
    var type: String,     // "Underground", "Elevated", "At-grade"
    var isActive: Boolean,
    var address: String = "",
    var latitude: String = "",
    var longitude: String = "",
    var hasParking: Boolean = true,
    var hasLift: Boolean = true,
    var hasEscalator: Boolean = false,
    var hasRestroom: Boolean = false,
    var hasTicketCounter: Boolean = true
)
