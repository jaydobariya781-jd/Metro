package com.example.m1

import java.io.Serializable

data class TicketModel(
    val ticketId: String,
    val fromStation: String,
    val toStation: String,
    val passengers: Int,
    val ticketType: String = "Single Journey",
    val date: String,
    val time: String,
    val fare: Double,
    val status: String = "PAID",
    val paymentMethod: String = "UPI",
    val qrData: String = ""
) : Serializable
