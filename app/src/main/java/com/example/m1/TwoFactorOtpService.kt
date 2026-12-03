package com.example.m1

import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors

/**
 * 2Factor.in SMS OTP Service for 4-digit OTP generation and verification.
 * Uses AUTOGEN3 to generate a 4-digit OTP and SMS/VERIFY to validate it.
 */
object TwoFactorOtpService {

    private const val API_KEY = "69908c90-eefe-11f1-b9b1-0200cd936042"
    private const val BASE_URL = "https://2factor.in/API/V1"

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun sendOtp(
        phoneNumber: String,
        onSuccess: (sessionId: String) -> Unit,
        onError: (message: String) -> Unit
    ) {
        val cleanPhone = phoneNumber.replace(" ", "").replace("-", "")
        executor.execute {
            try {
                val encodedPhone = URLEncoder.encode(cleanPhone, "UTF-8")
                val endpoint = "$BASE_URL/$API_KEY/SMS/$encodedPhone/AUTOGEN3"
                val (status, details) = executeGetRequest(endpoint)

                mainHandler.post {
                    if (status.equals("Success", ignoreCase = true) && details.isNotBlank()) {
                        onSuccess(details)
                    } else {
                        onError(details.ifBlank { "Failed to send OTP. Please try again." })
                    }
                }
            } catch (e: Exception) {
                mainHandler.post {
                    onError(e.localizedMessage ?: "Network error while sending OTP.")
                }
            }
        }
    }

    fun verifyOtp(
        sessionId: String,
        otpCode: String,
        onSuccess: () -> Unit,
        onError: (message: String) -> Unit
    ) {
        executor.execute {
            try {
                val encodedSession = URLEncoder.encode(sessionId.trim(), "UTF-8")
                val encodedOtp = URLEncoder.encode(otpCode.trim(), "UTF-8")
                val endpoint = "$BASE_URL/$API_KEY/SMS/VERIFY/$encodedSession/$encodedOtp"
                val (status, details) = executeGetRequest(endpoint)

                mainHandler.post {
                    if (status.equals("Success", ignoreCase = true)) {
                        onSuccess()
                    } else {
                        onError(details.ifBlank { "Invalid OTP. Please try again." })
                    }
                }
            } catch (e: Exception) {
                mainHandler.post {
                    onError(e.localizedMessage ?: "Network error while verifying OTP.")
                }
            }
        }
    }

    private fun executeGetRequest(urlString: String): Pair<String, String> {
        val url = URL(urlString)
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
            setRequestProperty("Accept", "application/json")
        }

        return try {
            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream ?: connection.inputStream
            }

            val body = BufferedReader(InputStreamReader(stream)).use { reader ->
                reader.readText()
            }

            val json = JSONObject(body)
            val status = json.optString("Status", "Error")
            val details = json.optString("Details", "Unexpected response (HTTP $responseCode)")
            status to details
        } finally {
            connection.disconnect()
        }
    }
}
