package com.example.m1

import android.content.Context
import com.example.m1.db.MetroDatabaseHelper

/**
 * Ticket & Session Manager backed by SQLite (MetroDatabaseHelper) for tickets
 * and SharedPreferences for login/onboarding session state.
 */
object TicketManager {
    private var loggedInUserPhone: String = "+91 98765 43210"
    private var isUserLoggedIn: Boolean = false

    private const val PREFS_NAME = "metro_app_prefs"
    private const val KEY_IS_LOGGED_IN = "is_logged_in"
    private const val KEY_USER_PHONE = "user_phone"
    private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"

    private fun db(context: Context?): MetroDatabaseHelper {
        return MetroDatabaseHelper.getInstance(context ?: MetroApp.instance)
    }

    fun setOnboardingCompleted(context: Context? = null) {
        context?.let {
            val prefs = it.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, true).apply()
        }
    }

    fun isOnboardingCompleted(context: Context? = null): Boolean {
        if (context != null) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
        }
        return false
    }

    fun setLoggedIn(context: Context? = null, phone: String) {
        isUserLoggedIn = true
        loggedInUserPhone = phone
        db(context).setPassengerPref(MetroDatabaseHelper.PREF_USER_PHONE, phone)
        context?.let {
            val prefs = it.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putBoolean(KEY_IS_LOGGED_IN, true)
                .putString(KEY_USER_PHONE, phone)
                .apply()
        }
    }

    fun isLoggedIn(context: Context? = null): Boolean {
        if (context != null) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (prefs.contains(KEY_IS_LOGGED_IN)) {
                isUserLoggedIn = prefs.getBoolean(KEY_IS_LOGGED_IN, false)
            }
        }
        return isUserLoggedIn
    }

    fun getUserPhone(context: Context? = null): String {
        val dbPhone = db(context).getPassengerPref(MetroDatabaseHelper.PREF_USER_PHONE, "")
        if (dbPhone.isNotEmpty()) {
            loggedInUserPhone = dbPhone
        } else if (context != null) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            loggedInUserPhone = prefs.getString(KEY_USER_PHONE, loggedInUserPhone) ?: loggedInUserPhone
        }
        return loggedInUserPhone
    }

    fun logout(context: Context? = null) {
        isUserLoggedIn = false
        context?.let {
            val prefs = it.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putBoolean(KEY_IS_LOGGED_IN, false)
                .apply()
        }
    }

    fun getAllTickets(context: Context? = null): List<TicketModel> {
        return db(context).getAllTickets()
    }

    fun getActiveTickets(context: Context? = null): List<TicketModel> {
        return db(context).getActiveTickets()
    }

    fun getHistoryTickets(context: Context? = null): List<TicketModel> {
        return db(context).getHistoryTickets()
    }

    fun saveTicket(context: Context? = null, ticket: TicketModel) {
        db(context).insertTicket(ticket)
    }

    fun getTicketById(context: Context? = null, ticketId: String): TicketModel? {
        return db(context).getTicketById(ticketId)
    }
}
