package com.example.m1.admin

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputFilter
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import com.example.m1.AvatarStorageHelper
import com.example.m1.MetroDialogHelper
import com.example.m1.NotificationsActivity
import com.example.m1.R
import com.example.m1.ValidationUtils
import com.google.android.material.button.MaterialButton

/**
 * Add / Edit Metro Station Activity for Admin Panel.
 * Allows creating a new station or editing an existing station with line, type,
 * location coordinates, facilities, and active operational status.
 */
class AdminAddStationActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_STATION_ID = "extra_station_id"
        const val EXTRA_DEFAULT_LINE = "extra_default_line"
    }

    private lateinit var etStationName: EditText
    private lateinit var etStationCode: EditText
    private lateinit var spinnerMetroLine: Spinner
    private lateinit var btnTypeUnderground: TextView
    private lateinit var btnTypeElevated: TextView
    private lateinit var btnTypeAtGrade: TextView
    private lateinit var etAddress: EditText
    private lateinit var etLatitude: EditText
    private lateinit var etLongitude: EditText
    private lateinit var switchParking: SwitchCompat
    private lateinit var switchLift: SwitchCompat
    private lateinit var switchEscalator: SwitchCompat
    private lateinit var switchRestroom: SwitchCompat
    private lateinit var switchTicketCounter: SwitchCompat
    private lateinit var switchStationActive: SwitchCompat
    private lateinit var btnCancel: MaterialButton
    private lateinit var btnSave: MaterialButton

    private val metroLines = listOf(
        StationManager.LINE_BLUE,
        StationManager.LINE_RED,
        StationManager.LINE_GREEN
    )

    private var selectedType = "Underground"
    private var editingStation: StationModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_add_station)

        initViews()
        setupHeader()
        setupLineSpinner()
        setupStationTypeToggle()
        populateIfEditing()
        setupActions()
        setupBottomNav()
    }

    override fun onResume() {
        super.onResume()
        AvatarStorageHelper.loadAdminAvatar(this, findViewById(R.id.iv_add_station_profile))
        updateStationTypeUI()
        AdminThemeHelper.applyTheme(this)
    }

    private fun initViews() {
        etStationName = findViewById(R.id.et_station_name)
        etStationCode = findViewById(R.id.et_station_code)
        spinnerMetroLine = findViewById(R.id.spinner_metro_line)
        btnTypeUnderground = findViewById(R.id.btn_type_underground)
        btnTypeElevated = findViewById(R.id.btn_type_elevated)
        btnTypeAtGrade = findViewById(R.id.btn_type_at_grade)
        etAddress = findViewById(R.id.et_station_address)
        etLatitude = findViewById(R.id.et_station_lat)
        etLongitude = findViewById(R.id.et_station_lng)
        switchParking = findViewById(R.id.switch_facility_parking)
        switchLift = findViewById(R.id.switch_facility_lift)
        switchEscalator = findViewById(R.id.switch_facility_escalator)
        switchRestroom = findViewById(R.id.switch_facility_restroom)
        switchTicketCounter = findViewById(R.id.switch_facility_ticket_counter)
        switchStationActive = findViewById(R.id.switch_station_active)
        btnCancel = findViewById(R.id.btn_cancel_station)
        btnSave = findViewById(R.id.btn_save_station)

        etStationCode.filters = arrayOf(InputFilter.AllCaps(), InputFilter.LengthFilter(5))
    }

    private fun setupHeader() {
        findViewById<ImageView>(R.id.btn_add_station_back)?.setOnClickListener {
            finish()
        }

        findViewById<TextView>(R.id.tv_admin_brand)?.setOnClickListener {
            navigateToAdminHome()
        }

        findViewById<FrameLayout>(R.id.fl_add_station_bell)?.setOnClickListener {
            val intent = Intent(this, NotificationsActivity::class.java).apply {
                putExtra(NotificationsActivity.EXTRA_AUDIENCE, "ADMIN")
            }
            startActivity(intent)
        }

        findViewById<ImageView>(R.id.iv_add_station_profile)?.setOnClickListener {
            Toast.makeText(this, "Logged in as Metro Administrator", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupLineSpinner() {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            metroLines
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerMetroLine.adapter = adapter
        MetroDialogHelper.attachChoiceDropdown(
            context = this,
            spinner = spinnerMetroLine,
            title = "Select Metro Corridor",
            options = metroLines.toTypedArray()
        )

        val defaultLine = intent.getStringExtra(EXTRA_DEFAULT_LINE)
        val defaultIdx = metroLines.indexOf(defaultLine)
        if (defaultIdx >= 0) {
            spinnerMetroLine.setSelection(defaultIdx)
        }
    }

    private fun setupStationTypeToggle() {
        val buttons = listOf(
            btnTypeUnderground to "Underground",
            btnTypeElevated to "Elevated",
            btnTypeAtGrade to "At-grade"
        )

        for ((btn, type) in buttons) {
            btn.setOnClickListener {
                selectedType = type
                updateStationTypeUI()
            }
        }
        updateStationTypeUI()
    }

    private fun updateStationTypeUI() {
        val buttons = listOf(
            btnTypeUnderground to "Underground",
            btnTypeElevated to "Elevated",
            btnTypeAtGrade to "At-grade"
        )

        val isDark = AdminThemeHelper.isDarkModeEnabled(this)
        for ((btn, type) in buttons) {
            if (selectedType == type) {
                btn.background = ContextCompat.getDrawable(this, R.drawable.bg_station_type_selected)
                btn.setTextColor(Color.WHITE)
                btn.setTypeface(null, Typeface.BOLD)
            } else {
                btn.background = null
                btn.setTextColor(Color.parseColor(if (isDark) "#94A3B8" else "#64748B"))
                btn.setTypeface(null, Typeface.NORMAL)
            }
        }
    }

    private fun populateIfEditing() {
        val stationId = intent.getStringExtra(EXTRA_STATION_ID) ?: return
        val station = StationManager.getStationById(stationId) ?: return
        editingStation = station

        findViewById<TextView>(R.id.tv_add_station_nav_title)?.text = "Edit Station"
        findViewById<TextView>(R.id.tv_add_station_heading)?.text = "Edit Metro Station"
        findViewById<TextView>(R.id.tv_add_station_subtitle)?.text =
            "Update station details, facilities, and active status."
        btnSave.text = "Update Station"

        etStationName.setText(station.name)
        etStationCode.setText(station.code)

        val lineIndex = metroLines.indexOf(station.line)
        if (lineIndex >= 0) {
            spinnerMetroLine.setSelection(lineIndex)
        }

        selectedType = station.type
        updateStationTypeUI()

        etAddress.setText(station.address)
        etLatitude.setText(station.latitude)
        etLongitude.setText(station.longitude)

        switchParking.isChecked = station.hasParking
        switchLift.isChecked = station.hasLift
        switchEscalator.isChecked = station.hasEscalator
        switchRestroom.isChecked = station.hasRestroom
        switchTicketCounter.isChecked = station.hasTicketCounter
        switchStationActive.isChecked = station.isActive
    }

    private fun setupActions() {
        btnCancel.setOnClickListener {
            finish()
        }

        btnSave.setOnClickListener {
            saveStation()
        }
    }

    private fun saveStation() {
        val name = etStationName.text.toString().trim()
        val allStations = StationManager.getStations()
        val currentId = editingStation?.id
        var code = etStationCode.text.toString().trim().uppercase()
        if (code.isEmpty() && name.length >= 2) {
            code = generateUniqueCode(name, allStations, currentId)
            etStationCode.setText(code)
        }
        val line = metroLines.getOrElse(spinnerMetroLine.selectedItemPosition) { StationManager.LINE_BLUE }
        val address = etAddress.text.toString().trim()
        val latitude = etLatitude.text.toString().trim()
        val longitude = etLongitude.text.toString().trim()

        if (name.length < 2) {
            etStationName.error = "Station name must be at least 2 characters"
            etStationName.requestFocus()
            return
        }

        if (!ValidationUtils.isValidStationCode(code)) {
            etStationCode.error = "Enter a 2–5 character alphanumeric code (e.g. OHC)"
            etStationCode.requestFocus()
            return
        }

        if (allStations.any { it.id != currentId && it.name.equals(name, ignoreCase = true) }) {
            etStationName.error = "A station named '$name' already exists"
            etStationName.requestFocus()
            return
        }
        if (allStations.any { it.id != currentId && it.code.equals(code, ignoreCase = true) }) {
            etStationCode.error = "Station code '$code' is already assigned"
            etStationCode.requestFocus()
            return
        }

        if (latitude.isNotEmpty() xor longitude.isNotEmpty()) {
            val targetField = if (latitude.isEmpty()) etLatitude else etLongitude
            targetField.error = "Provide both latitude and longitude"
            targetField.requestFocus()
            return
        }

        if (latitude.isNotEmpty()) {
            val latVal = latitude.toDoubleOrNull()
            if (latVal == null || latVal !in -90.0..90.0) {
                etLatitude.error = "Enter valid latitude (-90 to 90)"
                etLatitude.requestFocus()
                return
            }
        }

        if (longitude.isNotEmpty()) {
            val lngVal = longitude.toDoubleOrNull()
            if (lngVal == null || lngVal !in -180.0..180.0) {
                etLongitude.error = "Enter valid longitude (-180 to 180)"
                etLongitude.requestFocus()
                return
            }
        }

        val existing = editingStation
        if (existing != null) {
            StationManager.updateStation(
                id = existing.id,
                name = name,
                code = code,
                line = line,
                type = selectedType,
                isActive = switchStationActive.isChecked,
                address = address,
                latitude = latitude,
                longitude = longitude,
                hasParking = switchParking.isChecked,
                hasLift = switchLift.isChecked,
                hasEscalator = switchEscalator.isChecked,
                hasRestroom = switchRestroom.isChecked,
                hasTicketCounter = switchTicketCounter.isChecked
            )
            Toast.makeText(this, "Station '$name' updated", Toast.LENGTH_SHORT).show()
        } else {
            val newStation = StationModel(
                id = "ST-${System.currentTimeMillis() % 100000}",
                name = name,
                code = code,
                line = line,
                type = selectedType,
                isActive = switchStationActive.isChecked,
                address = address,
                latitude = latitude,
                longitude = longitude,
                hasParking = switchParking.isChecked,
                hasLift = switchLift.isChecked,
                hasEscalator = switchEscalator.isChecked,
                hasRestroom = switchRestroom.isChecked,
                hasTicketCounter = switchTicketCounter.isChecked
            )
            StationManager.addStation(newStation)
            Toast.makeText(this, "Station '$name' added to $line", Toast.LENGTH_SHORT).show()
        }

        finish()
    }

    private fun generateUniqueCode(
        name: String,
        existingStations: List<StationModel>,
        currentId: String?
    ): String {
        val lettersOnly = name.uppercase().filter { it.isLetterOrDigit() }
        val base = (if (lettersOnly.length >= 3) lettersOnly.take(3) else lettersOnly.padEnd(2, 'S'))
            .take(4)
        var candidate = base
        var suffix = 2
        while (existingStations.any { it.id != currentId && it.code.equals(candidate, ignoreCase = true) }) {
            candidate = "${base.take(3)}$suffix"
            suffix++
        }
        return candidate
    }

    private fun navigateToAdminHome() {
        val intent = Intent(this, AdminActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        }
        startActivity(intent)
        finish()
    }

    private fun setupBottomNav() {
        findViewById<LinearLayout>(R.id.nav_admin_home)?.setOnClickListener {
            navigateToAdminHome()
        }

        findViewById<LinearLayout>(R.id.nav_admin_users)?.setOnClickListener {
            val intent = Intent(this, AdminUsersActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            }
            startActivity(intent)
            finish()
        }

        findViewById<LinearLayout>(R.id.nav_admin_settings)?.setOnClickListener {
            val intent = Intent(this, AdminSettingsActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            }
            startActivity(intent)
            finish()
        }
    }
}
