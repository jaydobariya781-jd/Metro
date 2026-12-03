package com.example.m1

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.m1.admin.StationManager
import com.example.m1.admin.StationModel
import com.example.m1.db.MetroDatabaseHelper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng

/**
 * Central manager for Passenger Location Services:
 * - Persists user preference ("Always", "While Using the App", "Never")
 * - Verifies Android runtime permissions & device GPS toggle
 * - Fetches live/last coordinates via FusedLocationProviderClient
 * - Calculates distances to active Ahmedabad Metro stations
 */
object UserLocationHelper {

    const val MODE_ALWAYS = "Always"
    const val MODE_WHILE_USING = "While Using the App"
    const val MODE_NEVER = "Never"

    val DEFAULT_AHMEDABAD_CENTER = LatLng(23.0225, 72.5714)

    @Volatile
    var cachedLatLng: LatLng? = null
        private set

    fun getLocationMode(context: Context): String {
        val raw = MetroDatabaseHelper.getInstance(context)
            .getPassengerPref(MetroDatabaseHelper.PREF_LOCATION_MODE, MODE_ALWAYS)
        return when (raw) {
            MODE_ALWAYS, MODE_WHILE_USING, MODE_NEVER -> raw
            else -> MODE_ALWAYS
        }
    }

    fun setLocationMode(context: Context, mode: String) {
        val normalized = when (mode) {
            MODE_ALWAYS, MODE_WHILE_USING, MODE_NEVER -> mode
            else -> MODE_ALWAYS
        }
        MetroDatabaseHelper.getInstance(context)
            .setPassengerPref(MetroDatabaseHelper.PREF_LOCATION_MODE, normalized)
        context.getSharedPreferences("user_settings_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("location_mode", normalized)
            .apply()
        if (normalized == MODE_NEVER) {
            cachedLatLng = null
        }
    }

    fun isLocationModeEnabled(context: Context): Boolean {
        return getLocationMode(context) != MODE_NEVER
    }

    fun hasSystemPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isDeviceLocationEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return LocationManagerCompat.isLocationEnabled(lm)
    }

    fun canUseLocation(context: Context): Boolean {
        return isLocationModeEnabled(context) && hasSystemPermission(context)
    }

    fun clearCachedLocation() {
        cachedLatLng = null
    }

    @SuppressLint("MissingPermission")
    fun fetchCurrentLocation(context: Context, onResult: (LatLng?) -> Unit) {
        if (!canUseLocation(context)) {
            onResult(null)
            return
        }
        val appCtx = context.applicationContext
        val client = LocationServices.getFusedLocationProviderClient(appCtx)
        client.lastLocation
            .addOnSuccessListener { lastLoc ->
                if (lastLoc != null) {
                    val latLng = LatLng(lastLoc.latitude, lastLoc.longitude)
                    cachedLatLng = latLng
                    onResult(latLng)
                } else {
                    client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                        .addOnSuccessListener { freshLoc ->
                            if (freshLoc != null) {
                                val latLng = LatLng(freshLoc.latitude, freshLoc.longitude)
                                cachedLatLng = latLng
                                onResult(latLng)
                            } else {
                                requestSingleLocationFix(client, onResult)
                            }
                        }
                        .addOnFailureListener {
                            requestSingleLocationFix(client, onResult)
                        }
                }
            }
            .addOnFailureListener {
                onResult(cachedLatLng)
            }
    }

    @SuppressLint("MissingPermission")
    private fun requestSingleLocationFix(
        client: com.google.android.gms.location.FusedLocationProviderClient,
        onResult: (LatLng?) -> Unit
    ) {
        val mainHandler = Handler(Looper.getMainLooper())
        var delivered = false

        lateinit var callback: LocationCallback
        val timeoutRunnable = Runnable {
            if (!delivered) {
                delivered = true
                client.removeLocationUpdates(callback)
                onResult(cachedLatLng)
            }
        }

        callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                if (delivered) return
                delivered = true
                mainHandler.removeCallbacks(timeoutRunnable)
                client.removeLocationUpdates(this)
                val loc = result.lastLocation
                if (loc != null) {
                    val latLng = LatLng(loc.latitude, loc.longitude)
                    cachedLatLng = latLng
                    onResult(latLng)
                } else {
                    onResult(cachedLatLng)
                }
            }
        }

        val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L)
            .setMaxUpdates(1)
            .build()

        mainHandler.postDelayed(timeoutRunnable, 6000L)
        client.requestLocationUpdates(req, callback, Looper.getMainLooper())
            .addOnFailureListener {
                if (!delivered) {
                    delivered = true
                    mainHandler.removeCallbacks(timeoutRunnable)
                    onResult(cachedLatLng)
                }
            }
    }

    fun stationLatLng(station: StationModel): LatLng? {
        val lat = station.latitude.toDoubleOrNull() ?: return null
        val lng = station.longitude.toDoubleOrNull() ?: return null
        return LatLng(lat, lng)
    }

    fun distanceKm(from: LatLng, to: LatLng): Double {
        val results = FloatArray(1)
        Location.distanceBetween(from.latitude, from.longitude, to.latitude, to.longitude, results)
        return results[0] / 1000.0
    }

    fun findNearestStation(latLng: LatLng): Pair<StationModel, Double>? {
        val active = StationManager.getStations().filter { it.isActive }
        var best: Pair<StationModel, Double>? = null
        for (station in active) {
            val pos = stationLatLng(station) ?: continue
            val d = distanceKm(latLng, pos)
            if (best == null || d < best.second) {
                best = station to d
            }
        }
        return best
    }

    fun distanceToNamedStationKm(stationName: String, origin: LatLng?): Double? {
        origin ?: return null
        val match = StationManager.getStations().firstOrNull {
            it.isActive && (it.name.equals(stationName, ignoreCase = true) ||
                stationName.contains(it.name, ignoreCase = true) ||
                it.name.contains(stationName, ignoreCase = true))
        } ?: return null
        val pos = stationLatLng(match) ?: return null
        return distanceKm(origin, pos)
    }
}
