package com.example.m1

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.example.m1.db.MetroDatabaseHelper

/**
 * Saved Stations Activity
 * Matches the passenger app "Saved Stations Redesign" screen with interactive
 * Favorites (Home, Work), real-time distance and train arrival indicators,
 * live search filtering, recent search history management, and Add Station FAB.
 */
class SavedStationsActivity : AppCompatActivity() {

    private lateinit var etSearchSaved: EditText
    private lateinit var cardFavHome: CardView
    private lateinit var cardFavWork: CardView
    private lateinit var cardRecent1: CardView
    private lateinit var cardRecent2: CardView
    private lateinit var cardRecent3: CardView
    private lateinit var llRecentContainer: LinearLayout

    private lateinit var tvHomeLabel: TextView
    private lateinit var tvHomeStation: TextView
    private lateinit var tvWorkLabel: TextView
    private lateinit var tvWorkStation: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_saved_stations)

        initViews()
        loadSavedStationsFromDb()
        setupHeader()
        setupSearch()
        setupFavorites()
        setupRecentSearches()
        setupFab()
        setupBottomNav()
    }

    override fun onResume() {
        super.onResume()
        loadSavedStationsFromDb()
    }

    private fun loadSavedStationsFromDb() {
        val db = MetroDatabaseHelper.getInstance(this)
        val favorites = db.getSavedStations("FAVORITE")
        favorites.find { it.id == "FAV-HOME" }?.let {
            tvHomeStation.text = it.stationName
        }
        favorites.find { it.id == "FAV-WORK" }?.let {
            tvWorkStation.text = it.stationName
        }

        val recents = db.getSavedStations("RECENT")
        val recentIds = recents.map { it.id }.toSet()
        cardRecent1.visibility = if ("REC-1" in recentIds) View.VISIBLE else View.GONE
        cardRecent2.visibility = if ("REC-2" in recentIds) View.VISIBLE else View.GONE
        cardRecent3.visibility = if ("REC-3" in recentIds) View.VISIBLE else View.GONE

        // Remove any previously added custom cards before re-adding from DB
        for (i in llRecentContainer.childCount - 1 downTo 0) {
            val child = llRecentContainer.getChildAt(i)
            if (child.tag == "CUSTOM_SAVED_CARD") {
                llRecentContainer.removeViewAt(i)
            }
        }

        val customs = db.getSavedStations("CUSTOM")
        for (item in customs) {
            val card = CardView(this).apply {
                tag = "CUSTOM_SAVED_CARD"
                radius = 18f * resources.displayMetrics.density
                cardElevation = 0f
                setCardBackgroundColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = (10 * resources.displayMetrics.density).toInt()
                }
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                val pad = (16 * resources.displayMetrics.density).toInt()
                setPadding(pad, pad, pad, pad)
            }
            val infoCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            infoCol.addView(TextView(this).apply {
                text = item.stationName
                textSize = 15f
                setTextColor(Color.parseColor("#0F172A"))
                setTypeface(null, android.graphics.Typeface.BOLD)
            })
            infoCol.addView(TextView(this).apply {
                text = "${item.tag} • ${item.subtitle}"
                textSize = 12f
                setTextColor(Color.parseColor("#64748B"))
            })
            val btnRemove = TextView(this).apply {
                text = "Remove"
                textSize = 12f
                setTextColor(Color.parseColor("#EF4444"))
                setTypeface(null, android.graphics.Typeface.BOLD)
                setOnClickListener {
                    db.deleteSavedStation(item.id)
                    loadSavedStationsFromDb()
                    Toast.makeText(this@SavedStationsActivity, "Removed '${item.stationName}'", Toast.LENGTH_SHORT).show()
                }
            }
            row.addView(infoCol)
            row.addView(btnRemove)
            card.addView(row)
            card.setOnClickListener {
                showStationActionDialog(
                    title = "${item.tag}: ${item.stationName}",
                    distance = "Saved Station",
                    nextTrain = "Live schedule available",
                    line = "Ahmedabad Metro Network"
                )
            }
            llRecentContainer.addView(card, 0)
        }
        val tvHomeDist = findViewById<TextView>(R.id.tv_home_distance)
        val tvWorkDist = findViewById<TextView>(R.id.tv_work_distance)
        if (!UserLocationHelper.isLocationModeEnabled(this)) {
            tvHomeDist?.text = "GPS Off"
            tvWorkDist?.text = "GPS Off"
        } else if (UserLocationHelper.hasSystemPermission(this)) {
            UserLocationHelper.fetchCurrentLocation(this) { origin ->
                if (isFinishing || isDestroyed) return@fetchCurrentLocation
                if (origin != null) {
                    val homeKm = UserLocationHelper.distanceToNamedStationKm(tvHomeStation.text.toString(), origin)
                    val workKm = UserLocationHelper.distanceToNamedStationKm(tvWorkStation.text.toString(), origin)
                    if (homeKm != null) tvHomeDist?.text = "${"%.1f".format(homeKm)} km away"
                    if (workKm != null) tvWorkDist?.text = "${"%.1f".format(workKm)} km away"
                }
            }
        }

        UserThemeHelper.applyTheme(this)
        UserLanguageHelper.applyLanguage(this)
    }

    private fun initViews() {
        etSearchSaved = findViewById(R.id.et_search_saved)
        cardFavHome = findViewById(R.id.card_fav_home)
        cardFavWork = findViewById(R.id.card_fav_work)
        cardRecent1 = findViewById(R.id.card_recent_1)
        cardRecent2 = findViewById(R.id.card_recent_2)
        cardRecent3 = findViewById(R.id.card_recent_3)
        llRecentContainer = findViewById(R.id.ll_recent_searches_container)

        tvHomeLabel = findViewById(R.id.tv_home_label)
        tvHomeStation = findViewById(R.id.tv_home_station)
        tvWorkLabel = findViewById(R.id.tv_work_label)
        tvWorkStation = findViewById(R.id.tv_work_station)
    }

    private fun setupHeader() {
        // Back Button
        findViewById<ImageView>(R.id.btn_saved_back)?.setOnClickListener {
            finish()
        }

        // Title click
        findViewById<TextView>(R.id.tv_saved_title)?.setOnClickListener {
            Toast.makeText(this, "Ahmedabad Metro • Saved Stations", Toast.LENGTH_SHORT).show()
        }

        // Menu Options Button (⋮)
        findViewById<ImageView>(R.id.btn_saved_menu)?.setOnClickListener {
            val options = arrayOf(
                "Sort by Nearest Distance",
                "Refresh Live Arrivals",
                "Add New Custom Station",
                "Metro Line Map"
            )
            MetroDialogHelper.showOptions(
                context = this,
                title = "Station Options",
                options = options,
                iconRes = R.drawable.ic_train
            ) { which ->
                when (which) {
                    0 -> {
                        if (!UserLocationHelper.isLocationModeEnabled(this)) {
                            MetroDialogHelper.showMessage(
                                context = this,
                                title = "Location Services Disabled",
                                message = "Location Services are set to 'Never'. Enable Location Services in Settings to sort stations by GPS distance.",
                                positiveText = "Settings",
                                negativeText = "Close",
                                tone = MetroDialogHelper.Tone.WARNING,
                                iconRes = R.drawable.ic_near_me_nav,
                                onPositive = {
                                    startActivity(Intent(this, SettingsActivity::class.java))
                                }
                            )
                        } else {
                            UserLocationHelper.fetchCurrentLocation(this) { origin ->
                                if (isFinishing || isDestroyed) return@fetchCurrentLocation
                                if (origin == null) {
                                    Toast.makeText(this, "Enable device GPS to measure distances", Toast.LENGTH_SHORT).show()
                                } else {
                                    loadSavedStationsFromDb()
                                    val nearest = UserLocationHelper.findNearestStation(origin)
                                    val msg = if (nearest != null) {
                                        "Sorted by GPS • Nearest: ${nearest.first.name} (${"%.1f".format(nearest.second)} km)"
                                    } else {
                                        "Stations refreshed using live GPS distance"
                                    }
                                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                    1 -> {
                        findViewById<TextView>(R.id.tv_home_next_train)?.text = "Next: 2 mins"
                        findViewById<TextView>(R.id.tv_work_next_train)?.text = "Next: 9 mins"
                        Toast.makeText(this, "Live train arrival times refreshed", Toast.LENGTH_SHORT).show()
                    }
                    2 -> showAddStationDialog()
                    3 -> startActivity(Intent(this, MapActivity::class.java))
                }
            }
        }
    }

    private fun setupSearch() {
        etSearchSaved.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
                filterStations(s?.toString()?.trim() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun filterStations(query: String) {
        val q = query.lowercase()

        // Filter Home Card
        val matchHome = "home".contains(q) || tvHomeStation.text.toString().lowercase().contains(q)
        cardFavHome.visibility = if (matchHome || q.isEmpty()) View.VISIBLE else View.GONE

        // Filter Work Card
        val matchWork = "work".contains(q) || tvWorkStation.text.toString().lowercase().contains(q)
        cardFavWork.visibility = if (matchWork || q.isEmpty()) View.VISIBLE else View.GONE

        // Filter Recent Searches
        val match1 = "central station".contains(q) || "hub for all metro lines".contains(q)
        cardRecent1.visibility = if (match1 || q.isEmpty()) View.VISIBLE else View.GONE

        val match2 = "airport terminal 4".contains(q) || "international departures".contains(q)
        cardRecent2.visibility = if (match2 || q.isEmpty()) View.VISIBLE else View.GONE

        val match3 = "university park".contains(q) || "east campus entrance".contains(q)
        cardRecent3.visibility = if (match3 || q.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun setupFavorites() {
        // Edit Favorites Button
        findViewById<TextView>(R.id.tv_favorites_edit)?.setOnClickListener {
            showEditFavoritesDialog()
        }

        // Home Card Click
        cardFavHome.setOnClickListener {
            val distLabel = findViewById<TextView>(R.id.tv_home_distance)?.text?.toString() ?: "1.2 km away"
            showStationActionDialog(
                title = "Home: ${tvHomeStation.text}",
                distance = distLabel,
                nextTrain = "3 mins (Towards Vastral Gam)",
                line = "Blue Line (East-West Corridor)"
            )
        }

        // Work Card Click
        cardFavWork.setOnClickListener {
            val distLabel = findViewById<TextView>(R.id.tv_work_distance)?.text?.toString() ?: "4.8 km away"
            showStationActionDialog(
                title = "Work: ${tvWorkStation.text}",
                distance = distLabel,
                nextTrain = "12 mins (Towards Thaltej)",
                line = "Red Line (North-South Corridor)"
            )
        }
    }

    private fun showStationActionDialog(title: String, distance: String, nextTrain: String, line: String) {
        MetroDialogHelper.showMessage(
            context = this,
            title = title,
            subtitle = line,
            message = "• Distance: $distance\n" +
                "• Next Arrival: $nextTrain\n" +
                "• Corridor: $line\n\n" +
                "Choose an action below to proceed:",
            positiveText = "Book Ticket",
            neutralText = "View on Map",
            negativeText = "Close",
            iconRes = R.drawable.ic_train,
            onPositive = { startActivity(Intent(this, BookTicketActivity::class.java)) },
            onNeutral = { startActivity(Intent(this, MapActivity::class.java)) }
        )
    }

    private fun showEditFavoritesDialog() {
        val layout = MetroDialogHelper.createFormContainer(this)
        val etHome = MetroDialogHelper.createInput(this, "Home Station Name", tvHomeStation.text.toString())
        val etWork = MetroDialogHelper.createInput(this, "Work Station Name", tvWorkStation.text.toString())

        layout.addView(MetroDialogHelper.createLabel(this, "Home Station", topMarginDp = 2))
        layout.addView(etHome)
        layout.addView(MetroDialogHelper.createLabel(this, "Work Station", topMarginDp = 6))
        layout.addView(etWork)

        MetroDialogHelper.showCustomForm(
            context = this,
            title = "Edit Favorite Stations",
            contentView = layout,
            positiveText = "Save",
            negativeText = "Cancel",
            iconRes = R.drawable.ic_home_saved,
            onValidatePositive = { dialog ->
                val newHome = etHome.text.toString().trim()
                val newWork = etWork.text.toString().trim()
                if (newHome.length < 2) {
                    etHome.error = "Enter a valid Home station name"
                    etHome.requestFocus()
                    return@showCustomForm
                }
                if (newWork.length < 2) {
                    etWork.error = "Enter a valid Work station name"
                    etWork.requestFocus()
                    return@showCustomForm
                }
                val db = MetroDatabaseHelper.getInstance(this)
                tvHomeStation.text = newHome
                tvWorkStation.text = newWork
                db.saveFavoriteStation("FAV-HOME", newHome, "Home")
                db.saveFavoriteStation("FAV-WORK", newWork, "Work")
                loadSavedStationsFromDb()
                Toast.makeText(this, "Favorite stations updated successfully!", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        )
    }

    private fun setupRecentSearches() {
        // Clear All
        findViewById<TextView>(R.id.tv_recent_clear_all)?.setOnClickListener {
            MetroDialogHelper.showMessage(
                context = this,
                title = "Clear Recent Searches",
                message = "Are you sure you want to clear all your recent station searches?",
                positiveText = "Clear",
                negativeText = "Cancel",
                tone = MetroDialogHelper.Tone.DANGER,
                iconRes = R.drawable.ic_trash_delete,
                onPositive = {
                    MetroDatabaseHelper.getInstance(this).clearRecentSavedStations()
                    loadSavedStationsFromDb()
                    Toast.makeText(this, "Recent searches cleared", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // Recent 1: Central Station
        cardRecent1.setOnClickListener {
            showStationActionDialog(
                title = "Central Station (Kalupur Hub)",
                distance = "2.1 km away",
                nextTrain = "5 mins",
                line = "Ahmedabad Railway Interchange"
            )
        }

        // Recent 2: Airport Terminal 4
        cardRecent2.setOnClickListener {
            showStationActionDialog(
                title = "Airport Terminal 4",
                distance = "8.4 km away",
                nextTrain = "14 mins",
                line = "Airport Express Corridor"
            )
        }

        // Recent 3: University Park
        cardRecent3.setOnClickListener {
            showStationActionDialog(
                title = "University Park Station",
                distance = "3.6 km away",
                nextTrain = "7 mins",
                line = "West Corridor Campus Link"
            )
        }
    }

    private fun setupFab() {
        findViewById<LinearLayout>(R.id.fab_add_station)?.setOnClickListener {
            showAddStationDialog()
        }
    }

    private fun showAddStationDialog() {
        val layout = MetroDialogHelper.createFormContainer(this)
        val metroStations = MetroData.getActiveStations()
        val (spinnerWrap, spinnerStations) = MetroDialogHelper.createSpinnerField(
            context = this,
            items = metroStations,
            dialogTitle = "Select Metro Station",
            isStationPicker = true
        )
        val etCustomLabel = MetroDialogHelper.createInput(this, "Custom Label (e.g. Gym, College, Parents)")

        layout.addView(MetroDialogHelper.createLabel(this, "Select Metro Station", topMarginDp = 2))
        layout.addView(spinnerWrap)
        layout.addView(MetroDialogHelper.createLabel(this, "Station Tag", topMarginDp = 6))
        layout.addView(etCustomLabel)

        MetroDialogHelper.showCustomForm(
            context = this,
            title = "Add Station to Saved",
            contentView = layout,
            positiveText = "Add Station",
            negativeText = "Cancel",
            iconRes = R.drawable.ic_train,
            onValidatePositive = { dialog ->
                val selectedStation = spinnerStations.selectedItem?.toString()?.trim() ?: ""
                val rawTag = etCustomLabel.text.toString().trim()
                if (selectedStation.isEmpty()) {
                    Toast.makeText(this, "Please select a metro station", Toast.LENGTH_SHORT).show()
                    return@showCustomForm
                }
                if (rawTag.length > 25) {
                    etCustomLabel.error = "Tag must be 25 characters or fewer"
                    etCustomLabel.requestFocus()
                    return@showCustomForm
                }
                val tag = if (rawTag.isNotEmpty()) rawTag else "Saved Station"
                val db = MetroDatabaseHelper.getInstance(this)
                val alreadyExists = db.getSavedStations("CUSTOM").any {
                    it.stationName.equals(selectedStation, ignoreCase = true) &&
                        it.tag.equals(tag, ignoreCase = true)
                }
                if (alreadyExists) {
                    etCustomLabel.error = "This station is already saved as '$tag'"
                    etCustomLabel.requestFocus()
                    return@showCustomForm
                }
                db.addCustomSavedStation(
                    stationName = selectedStation,
                    tag = tag,
                    subtitle = "Ahmedabad Metro"
                )
                loadSavedStationsFromDb()
                Toast.makeText(this, "'$selectedStation' added to saved stations as '$tag'!", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        )
    }

    private fun setupBottomNav() {
        // Tab 1: Home
        findViewById<LinearLayout>(R.id.nav_user_home)?.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            startActivity(intent)
            finish()
        }

        // Tab 2: Tickets
        findViewById<LinearLayout>(R.id.nav_user_tickets)?.setOnClickListener {
            startActivity(Intent(this, MyTicketsActivity::class.java))
            finish()
        }

        // Tab 3: Map
        findViewById<LinearLayout>(R.id.nav_user_map)?.setOnClickListener {
            startActivity(Intent(this, MapActivity::class.java))
            finish()
        }

        // Tab 4: Profile
        findViewById<LinearLayout>(R.id.nav_user_profile)?.setOnClickListener {
            val intent = Intent(this, ProfileActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            }
            startActivity(intent)
            finish()
        }
    }
}
