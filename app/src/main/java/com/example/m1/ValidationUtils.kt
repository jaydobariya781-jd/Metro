package com.example.m1

import android.util.Patterns

/**
 * Shared input validation helpers for phone numbers, names, emails, and coordinates.
 */
object ValidationUtils {

    private val INDIAN_MOBILE_REGEX = Regex("^[6-9][0-9]{9}$")
    private val NAME_REGEX = Regex("^[a-zA-Z][a-zA-Z\\s.'-]{1,49}$")
    private val STATION_CODE_REGEX = Regex("^[A-Z0-9]{2,5}$")

    fun extractIndianMobile10(raw: String): String {
        val digitsOnly = raw.trim().replace(Regex("[^0-9]"), "")
        return when {
            digitsOnly.length == 12 && digitsOnly.startsWith("91") -> digitsOnly.substring(2)
            digitsOnly.length == 11 && digitsOnly.startsWith("0") -> digitsOnly.substring(1)
            else -> digitsOnly
        }
    }

    fun isValidIndianMobile(raw: String): Boolean {
        return extractIndianMobile10(raw).matches(INDIAN_MOBILE_REGEX)
    }

    fun formatIndianE164(raw: String): String {
        val digits10 = extractIndianMobile10(raw)
        return "+91$digits10"
    }

    fun formatIndianDisplay(raw: String): String {
        val digits10 = extractIndianMobile10(raw)
        return if (digits10.length == 10) {
            "+91 ${digits10.substring(0, 5)} ${digits10.substring(5)}"
        } else {
            raw.trim()
        }
    }

    fun isValidPersonName(name: String): Boolean {
        return name.trim().matches(NAME_REGEX)
    }

    fun isValidEmail(email: String): Boolean {
        return Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    }

    fun isValidStationCode(code: String): Boolean {
        return code.trim().uppercase().matches(STATION_CODE_REGEX)
    }
}
