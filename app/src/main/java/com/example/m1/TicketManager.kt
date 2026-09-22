package com.example.m1

import android.content.Context

/**
 * Pure in-memory Ticket & Session Manager.
 * No database, SQLite, Room, or external storage used.
 * Simple and ideal for college project demonstration.
 */
object TicketManager {
    private var loggedInUserPhone: String = "+91 98765 43210"
    private var isUserLoggedIn: Boolean = false

    // Simple in-memory list of metro tickets
    private val ticketsList = mutableListOf(
        TicketModel(
            ticketId = "AMD202609200101",
            fromStation = "Thaltej",
            toStation = "Vastral Gam",
            passengers = 1,
            ticketType = "Single Journey",
            date = "20 Sep 2026",
            time = "06:45 PM",
            fare = 25.0,
            status = "PAID",
            paymentMethod = "UPI",
            qrData = "TicketID: AMD202609200101\nFrom: Thaltej\nTo: Vastral Gam\nPassengers: 1\nFare: ₹25.00\nStatus: PAID"
        ),
        TicketModel(
            ticketId = "AMD202609190204",
            fromStation = "Sabarmati",
            toStation = "Old High Court",
            passengers = 2,
            ticketType = "Single Journey",
            date = "19 Sep 2026",
            time = "09:30 AM",
            fare = 30.0,
            status = "PAID",
            paymentMethod = "Card",
            qrData = "TicketID: AMD202609190204\nFrom: Sabarmati\nTo: Old High Court\nPassengers: 2\nFare: ₹30.00\nStatus: PAID"
        )
    )

    fun setLoggedIn(context: Context? = null, phone: String) {
        isUserLoggedIn = true
        loggedInUserPhone = phone
    }

    fun isLoggedIn(context: Context? = null): Boolean {
        return isUserLoggedIn
    }

    fun getUserPhone(context: Context? = null): String {
        return loggedInUserPhone
    }

    fun logout(context: Context? = null) {
        isUserLoggedIn = false
    }

    fun getAllTickets(context: Context? = null): List<TicketModel> {
        return ticketsList
    }

    fun saveTicket(context: Context? = null, ticket: TicketModel) {
        ticketsList.add(0, ticket)
    }

    fun getTicketById(context: Context? = null, ticketId: String): TicketModel? {
        return ticketsList.find { it.ticketId == ticketId }
    }
}
