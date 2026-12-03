package com.example.m1

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.m1.admin.StationManager
import com.example.m1.admin.StationModel
import com.example.m1.db.MetroDatabaseHelper
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolylineOptions

/**
 * MapFragment
 * Live Google Maps screen displaying all active Ahmedabad Metro stations and
 * color-coded corridors (Blue, Red, Green) from SQLite, with line filtering,
 * station search, GPS My Location centering, and instant ticket booking.
 */
class MapFragment : Fragment(), OnMapReadyCallback {

    private var googleMap: GoogleMap? = null
    private var currentLineFilter = StationManager.LINE_ALL
    private var currentUserLatLng = LatLng(23.0225, 72.5714) // Ahmedabad center default
    private val stationMarkers = mutableMapOf<String, Marker>()

    private lateinit var chipAll: TextView
    private lateinit var chipBlue: TextView
    private lateinit var chipRed: TextView
    private lateinit var chipGreen: TextView

    private var awaitingGpsSettingsReturn = false

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ctx = context ?: return@registerForActivityResult
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            if (!UserLocationHelper.isLocationModeEnabled(ctx)) {
                UserLocationHelper.setLocationMode(ctx, UserLocationHelper.MODE_WHILE_USING)
            }
            view?.findViewById<ImageView>(R.id.btn_map_my_location)?.alpha = 1.0f
            ensureDeviceGpsAndCenter()
        } else {
            UserLocationHelper.setLocationMode(ctx, UserLocationHelper.MODE_NEVER)
            syncLocationStateWithPreference()
            val permanentlyDenied = !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) &&
                !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (permanentlyDenied) {
                MetroDialogHelper.showMessage(
                    context = ctx,
                    title = "Turn On Location Permission",
                    message = "Location permission is blocked. Open App Settings to allow location access for showing your position on the metro map.",
                    positiveText = "App Settings",
                    negativeText = "Cancel",
                    tone = MetroDialogHelper.Tone.WARNING,
                    iconRes = R.drawable.ic_near_me_nav,
                    onPositive = {
                        startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", ctx.packageName, null)
                            }
                        )
                    }
                )
            } else {
                Toast.makeText(
                    ctx,
                    "Location permission denied. Showing Ahmedabad Metro center.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private val gpsResolutionLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val ctx = context ?: return@registerForActivityResult
        if (result.resultCode == Activity.RESULT_OK) {
            enableMyLocationAndCenter()
        } else {
            Toast.makeText(
                ctx,
                "Please turn on device Location to center on your position.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_map, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initFilterChips(view)
        setupControls(view)
        refreshNearbyCards(view)

        val mapFrag = childFragmentManager.findFragmentById(R.id.map_fragment) as? SupportMapFragment
        mapFrag?.getMapAsync(this)
    }

    override fun onResume() {
        super.onResume()
        syncLocationStateWithPreference()
        if (awaitingGpsSettingsReturn) {
            awaitingGpsSettingsReturn = false
            context?.let { ctx ->
                if (UserLocationHelper.canUseLocation(ctx) && UserLocationHelper.isDeviceLocationEnabled(ctx)) {
                    enableMyLocationAndCenter()
                }
            }
        }
        view?.let { root ->
            refreshNearbyCards(root)
            updateFilterChipsUI()
            context?.let { ctx ->
                UserThemeHelper.applyTheme(ctx, root)
                UserLanguageHelper.applyLanguage(ctx, root)
                UserThemeHelper.applyMapStyle(ctx, googleMap)
            }
        }
        renderStationsOnMap(fitCamera = false)
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map.apply {
            uiSettings.isZoomControlsEnabled = false
            uiSettings.isCompassEnabled = true
            uiSettings.isMapToolbarEnabled = false
            uiSettings.isMyLocationButtonEnabled = false
            moveCamera(CameraUpdateFactory.newLatLngZoom(currentUserLatLng, 12f))
        }
        context?.let { UserThemeHelper.applyMapStyle(it, googleMap) }

        map.setOnInfoWindowClickListener { marker ->
            val station = marker.tag as? StationModel
            if (station != null) {
                openBookTicketForStation(station.name)
            }
        }

        map.setOnMarkerClickListener { marker ->
            marker.showInfoWindow()
            val station = marker.tag as? StationModel
            if (station != null) {
                view?.findViewById<TextView>(R.id.tv_map_search_hint)?.text =
                    "${station.name} (${station.code}) — Tap popup to Book"
            }
            false
        }

        syncLocationStateWithPreference()
        renderStationsOnMap(fitCamera = true)
    }

    private fun initFilterChips(view: View) {
        chipAll = view.findViewById(R.id.chip_map_all)
        chipBlue = view.findViewById(R.id.chip_map_blue)
        chipRed = view.findViewById(R.id.chip_map_red)
        chipGreen = view.findViewById(R.id.chip_map_green)

        val chips = listOf(
            chipAll to StationManager.LINE_ALL,
            chipBlue to StationManager.LINE_BLUE,
            chipRed to StationManager.LINE_RED,
            chipGreen to StationManager.LINE_GREEN
        )

        for ((chip, line) in chips) {
            chip.setOnClickListener {
                if (currentLineFilter != line) {
                    currentLineFilter = line
                    updateFilterChipsUI()
                    renderStationsOnMap(fitCamera = true)
                    view?.let { root -> refreshNearbyCards(root) }
                }
            }
        }
        updateFilterChipsUI()
    }

    private fun updateFilterChipsUI() {
        val ctx = context ?: return
        val chips = listOf(
            chipAll to StationManager.LINE_ALL,
            chipBlue to StationManager.LINE_BLUE,
            chipRed to StationManager.LINE_RED,
            chipGreen to StationManager.LINE_GREEN
        )

        for ((chip, line) in chips) {
            val selected = currentLineFilter == line
            if (selected) {
                chip.background = ContextCompat.getDrawable(ctx, R.drawable.bg_station_filter_active)
                chip.setTextColor(Color.WHITE)
                chip.setTypeface(null, Typeface.BOLD)
            } else {
                chip.background = ContextCompat.getDrawable(ctx, R.drawable.bg_station_filter_inactive)
                chip.setTextColor(Color.parseColor("#64748B"))
                chip.setTypeface(null, Typeface.NORMAL)
            }
        }
        view?.let {
            UserThemeHelper.applyTheme(ctx, it)
            UserLanguageHelper.applyLanguage(ctx, it)
        }
    }

    private fun setupControls(view: View) {
        view.findViewById<CardView>(R.id.card_search)?.setOnClickListener {
            showStationPickerDialog(title = "Find Metro Station", sortByDistance = false)
        }

        view.findViewById<TextView>(R.id.btn_map_trains)?.setOnClickListener {
            startActivity(Intent(requireContext(), SearchTrainsActivity::class.java))
        }

        view.findViewById<TextView>(R.id.tv_see_all_nearby)?.setOnClickListener {
            showStationPickerDialog(title = "Nearby Metro Stations", sortByDistance = true)
        }

        view.findViewById<ImageView>(R.id.btn_map_recenter)?.setOnClickListener {
            renderStationsOnMap(fitCamera = true)
        }

        view.findViewById<ImageView>(R.id.btn_map_my_location)?.setOnClickListener {
            handleMyLocationButtonClick()
        }
    }

    private fun renderStationsOnMap(fitCamera: Boolean) {
        val map = googleMap ?: return
        map.clear()
        stationMarkers.clear()

        val activeStations = StationManager.getStations(lineFilter = currentLineFilter)
            .filter { it.isActive }

        val boundsBuilder = LatLngBounds.Builder()
        var validPointCount = 0

        // Draw corridor polylines grouped by metro line
        val linesToDraw = if (currentLineFilter == StationManager.LINE_ALL) {
            listOf(StationManager.LINE_BLUE, StationManager.LINE_RED, StationManager.LINE_GREEN)
        } else {
            listOf(currentLineFilter)
        }

        for (lineName in linesToDraw) {
            val linePoints = activeStations
                .filter { it.line.equals(lineName, ignoreCase = true) }
                .mapNotNull { stationLatLng(it) }

            if (linePoints.size >= 2) {
                map.addPolyline(
                    PolylineOptions()
                        .addAll(linePoints)
                        .width(9f)
                        .color(getLineColor(lineName))
                        .geodesic(true)
                )
            }
        }

        // Add station markers
        for (station in activeStations) {
            val pos = stationLatLng(station) ?: continue
            validPointCount++
            boundsBuilder.include(pos)

            val markerHue = when (station.line) {
                StationManager.LINE_RED -> BitmapDescriptorFactory.HUE_RED
                StationManager.LINE_GREEN -> BitmapDescriptorFactory.HUE_GREEN
                else -> BitmapDescriptorFactory.HUE_AZURE
            }

            val marker = map.addMarker(
                MarkerOptions()
                    .position(pos)
                    .title("${station.name} (${station.code})")
                    .snippet("${station.line} • ${station.type} • Tap to Book")
                    .icon(BitmapDescriptorFactory.defaultMarker(markerHue))
            )
            if (marker != null) {
                marker.tag = station
                stationMarkers[station.id] = marker
            }
        }

        if (fitCamera && validPointCount > 0) {
            try {
                if (validPointCount == 1) {
                    val onlyPoint = boundsBuilder.build().center
                    map.animateCamera(CameraUpdateFactory.newLatLngZoom(onlyPoint, 14f))
                } else {
                    val paddingPx = (48 * resources.displayMetrics.density).toInt()
                    map.animateCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), paddingPx))
                }
            } catch (_: Exception) {
                map.moveCamera(CameraUpdateFactory.newLatLngZoom(currentUserLatLng, 12f))
            }
        }
    }

    private fun refreshNearbyCards(root: View) {
        val ctx = context ?: return
        val stationsWithCoords = StationManager.getStations(lineFilter = currentLineFilter)
            .filter { it.isActive && stationLatLng(it) != null }
            .sortedBy { distanceKm(currentUserLatLng, stationLatLng(it)!!) }

        val usingLiveGps = UserLocationHelper.canUseLocation(ctx) && UserLocationHelper.cachedLatLng != null
        val first = stationsWithCoords.getOrNull(0)
        val second = stationsWithCoords.getOrNull(1)

        val card1 = root.findViewById<CardView>(R.id.card_station_old_high_court)
        val card2 = root.findViewById<CardView>(R.id.card_station_sabarmati)

        bindNearbyCard(
            root = root,
            card = card1,
            station = first,
            nameId = R.id.tv_nearby_1_name,
            metaId = R.id.tv_nearby_1_meta,
            bookId = R.id.btn_nearby_1_book,
            usingLiveGps = usingLiveGps
        )

        bindNearbyCard(
            root = root,
            card = card2,
            station = second,
            nameId = R.id.tv_nearby_2_name,
            metaId = R.id.tv_nearby_2_meta,
            bookId = R.id.btn_nearby_2_book,
            usingLiveGps = usingLiveGps
        )
    }

    private fun bindNearbyCard(
        root: View,
        card: CardView?,
        station: StationModel?,
        nameId: Int,
        metaId: Int,
        bookId: Int,
        usingLiveGps: Boolean
    ) {
        if (station == null) {
            card?.visibility = View.GONE
            return
        }
        card?.visibility = View.VISIBLE
        val pos = stationLatLng(station)
        val distStr = if (pos != null) {
            val km = distanceKm(currentUserLatLng, pos)
            val prefix = if (usingLiveGps) "" else "~"
            "$prefix${"%.1f".format(km)} km"
        } else {
            "Active"
        }
        root.findViewById<TextView>(nameId)?.text = "${station.name} (${station.code})"
        root.findViewById<TextView>(metaId)?.text = "${station.line} • ${station.type} • $distStr"

        card?.setOnClickListener {
            focusStationOrBook(station)
        }
        root.findViewById<TextView>(bookId)?.setOnClickListener {
            openBookTicketForStation(station.name)
        }
    }

    private fun focusStationOrBook(station: StationModel) {
        val ctx = context ?: return
        val pos = stationLatLng(station)
        if (pos != null && googleMap != null) {
            googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(pos, 15f))
            stationMarkers[station.id]?.showInfoWindow()
        }
        view?.findViewById<TextView>(R.id.tv_map_search_hint)?.text =
            "${station.name} (${station.code}) • ${station.line}"

        val distLine = if (pos != null) {
            val km = distanceKm(currentUserLatLng, pos)
            val walkInfo = if (km <= 3.0) {
                val mins = (km * 12).toInt().coerceAtLeast(2)
                " (~$mins min walk)"
            } else {
                ""
            }
            "• Distance: ${"%.1f".format(km)} km away$walkInfo\n"
        } else {
            ""
        }

        val facilities = buildList {
            if (station.hasTicketCounter) add("Ticket Counter")
            if (station.hasLift) add("Lift")
            if (station.hasEscalator) add("Escalator")
            if (station.hasParking) add("Parking")
            if (station.hasRestroom) add("Restroom")
        }.joinToString(", ").ifEmpty { "Standard Metro Station" }

        val addressLine = if (station.address.isNotBlank()) "• Address: ${station.address}\n" else ""

        MetroDialogHelper.showMessage(
            context = ctx,
            title = "${station.name} (${station.code})",
            subtitle = "${station.line} • ${station.type}",
            message = "• Corridor: ${station.line} (${station.type})\n" +
                distLine +
                addressLine +
                "• Facilities: $facilities\n\n" +
                "Book a ticket from ${station.name} or save it for quick access?",
            positiveText = "Book Ticket",
            neutralText = "Save Station",
            negativeText = "View on Map",
            iconRes = R.drawable.ic_train,
            onPositive = { openBookTicketForStation(station.name) },
            onNeutral = {
                MetroDatabaseHelper.getInstance(ctx).addCustomSavedStation(
                    stationName = station.name,
                    tag = station.line,
                    subtitle = "${station.type} • Code ${station.code}"
                )
                Toast.makeText(ctx, "'${station.name}' added to Saved Stations", Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun showStationPickerDialog(title: String, sortByDistance: Boolean = true) {
        val ctx = context ?: return
        val allActive = StationManager.getStations(lineFilter = StationManager.LINE_ALL)
            .filter { it.isActive }
        val sortedBase = if (sortByDistance) {
            allActive.sortedBy { st ->
                stationLatLng(st)?.let { distanceKm(currentUserLatLng, it) } ?: Double.MAX_VALUE
            }
        } else {
            allActive
        }

        if (sortedBase.isEmpty()) {
            Toast.makeText(ctx, "No active stations found", Toast.LENGTH_SHORT).show()
            return
        }

        MetroDialogHelper.showStationPicker(
            context = ctx,
            title = title,
            stations = sortedBase,
            initialLineFilter = currentLineFilter,
            originLatLng = currentUserLatLng,
            anchorBottom = false,
            onStationSelected = { chosen -> focusStationOrBook(chosen) }
        )
    }

    private fun openBookTicketForStation(stationName: String) {
        val intent = Intent(requireContext(), BookTicketActivity::class.java).apply {
            putExtra("FROM_STATION", stationName)
        }
        startActivity(intent)
    }

    @SuppressLint("MissingPermission")
    private fun syncLocationStateWithPreference() {
        val ctx = context ?: return
        val btnLocate = view?.findViewById<ImageView>(R.id.btn_map_my_location)
        if (!UserLocationHelper.isLocationModeEnabled(ctx)) {
            try {
                googleMap?.isMyLocationEnabled = false
            } catch (_: SecurityException) {
            }
            currentUserLatLng = UserLocationHelper.DEFAULT_AHMEDABAD_CENTER
            btnLocate?.alpha = 0.6f
            view?.let { refreshNearbyCards(it) }
            return
        }

        btnLocate?.alpha = 1.0f
        if (UserLocationHelper.hasSystemPermission(ctx)) {
            enableMyLocationSilently()
        }
    }

    @SuppressLint("MissingPermission")
    private fun enableMyLocationSilently() {
        val ctx = context ?: return
        if (!UserLocationHelper.canUseLocation(ctx)) return
        try {
            googleMap?.isMyLocationEnabled = true
        } catch (_: SecurityException) {
            return
        }
        UserLocationHelper.fetchCurrentLocation(ctx) { latLng ->
            if (latLng != null && isAdded) {
                currentUserLatLng = latLng
                view?.let { refreshNearbyCards(it) }
            }
        }
    }

    private fun handleMyLocationButtonClick() {
        val ctx = context ?: return
        if (!UserLocationHelper.isLocationModeEnabled(ctx)) {
            MetroDialogHelper.showMessage(
                context = ctx,
                title = "Turn On Location",
                message = "App Location Services are currently set to 'Never'. Enable 'While Using the App' to show your live location on the map?",
                positiveText = "Turn On",
                negativeText = "Cancel",
                tone = MetroDialogHelper.Tone.INFO,
                iconRes = R.drawable.ic_near_me_nav,
                onPositive = {
                    UserLocationHelper.setLocationMode(ctx, UserLocationHelper.MODE_WHILE_USING)
                    view?.findViewById<ImageView>(R.id.btn_map_my_location)?.alpha = 1.0f
                    proceedAfterAppLocationEnabled()
                }
            )
            return
        }
        proceedAfterAppLocationEnabled()
    }

    private fun proceedAfterAppLocationEnabled() {
        val ctx = context ?: return
        if (!UserLocationHelper.hasSystemPermission(ctx)) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
            return
        }
        ensureDeviceGpsAndCenter()
    }

    private fun ensureDeviceGpsAndCenter() {
        val ctx = context ?: return
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000L).build()
        val settingsRequest = LocationSettingsRequest.Builder()
            .addLocationRequest(locationRequest)
            .setAlwaysShow(true)
            .build()

        LocationServices.getSettingsClient(ctx)
            .checkLocationSettings(settingsRequest)
            .addOnSuccessListener {
                if (isAdded) enableMyLocationAndCenter()
            }
            .addOnFailureListener { exception ->
                if (!isAdded) return@addOnFailureListener
                if (exception is ResolvableApiException) {
                    try {
                        val intentSenderRequest = IntentSenderRequest.Builder(exception.resolution).build()
                        gpsResolutionLauncher.launch(intentSenderRequest)
                    } catch (_: Exception) {
                        showManualGpsEnableDialog()
                    }
                } else if (!UserLocationHelper.isDeviceLocationEnabled(ctx)) {
                    showManualGpsEnableDialog()
                } else {
                    enableMyLocationAndCenter()
                }
            }
    }

    private fun showManualGpsEnableDialog() {
        val ctx = context ?: return
        MetroDialogHelper.showMessage(
            context = ctx,
            title = "Turn On Device Location",
            message = "Your phone's Location (GPS) is turned off. Please turn on Location to center the map on your current position and nearest metro stations.",
            positiveText = "Turn On",
            negativeText = "Cancel",
            tone = MetroDialogHelper.Tone.WARNING,
            iconRes = R.drawable.ic_near_me_nav,
            onPositive = {
                awaitingGpsSettingsReturn = true
                startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            }
        )
    }

    @SuppressLint("MissingPermission")
    private fun enableMyLocationAndCenter() {
        val ctx = context ?: return
        if (!UserLocationHelper.canUseLocation(ctx)) return
        try {
            googleMap?.isMyLocationEnabled = true
        } catch (_: SecurityException) {
            return
        }
        Toast.makeText(ctx, "Fetching your current GPS location...", Toast.LENGTH_SHORT).show()
        UserLocationHelper.fetchCurrentLocation(ctx) { latLng ->
            if (!isAdded) return@fetchCurrentLocation
            if (latLng != null) {
                currentUserLatLng = latLng
                googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15f))
                view?.let { refreshNearbyCards(it) }
                val nearest = UserLocationHelper.findNearestStation(latLng)
                if (nearest != null) {
                    val (station, km) = nearest
                    Toast.makeText(
                        ctx,
                        "Nearest Metro: ${station.name} (${"%.1f".format(km)} km away)",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } else if (!UserLocationHelper.isDeviceLocationEnabled(ctx)) {
                showManualGpsEnableDialog()
            } else {
                Toast.makeText(ctx, "Unable to get GPS lock yet. Move outdoors or wait a moment.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun stationLatLng(station: StationModel): LatLng? {
        val lat = station.latitude.toDoubleOrNull() ?: return null
        val lng = station.longitude.toDoubleOrNull() ?: return null
        return LatLng(lat, lng)
    }

    private fun distanceKm(from: LatLng, to: LatLng): Double {
        val results = FloatArray(1)
        Location.distanceBetween(from.latitude, from.longitude, to.latitude, to.longitude, results)
        return results[0] / 1000.0
    }

    private fun getLineColor(line: String): Int {
        return when (line) {
            StationManager.LINE_RED -> Color.parseColor("#EF4444")
            StationManager.LINE_GREEN -> Color.parseColor("#16A34A")
            else -> Color.parseColor("#1A56C4")
        }
    }
}
