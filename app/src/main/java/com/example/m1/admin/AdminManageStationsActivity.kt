package com.example.m1.admin

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.m1.AvatarStorageHelper
import com.example.m1.NotificationsActivity
import com.example.m1.MetroDialogHelper
import com.example.m1.R
import com.google.android.material.button.MaterialButton

/**
 * Manage Stations Activity for Admin Panel.
 * Supports viewing, searching by name/code, filtering by metro line,
 * live status counts, and full CRUD operations on metro stations.
 */
class AdminManageStationsActivity : AppCompatActivity() {

    private lateinit var etSearchStations: EditText
    private lateinit var btnClearSearch: TextView
    private lateinit var pillAll: TextView
    private lateinit var pillBlue: TextView
    private lateinit var pillRed: TextView
    private lateinit var pillGreen: TextView
    private lateinit var tvStatTotal: TextView
    private lateinit var tvStatActive: TextView
    private lateinit var tvStatInactive: TextView
    private lateinit var llStationsContainer: LinearLayout
    private lateinit var btnAddNewStation: MaterialButton

    private var currentQuery = ""
    private var currentLineFilter = StationManager.LINE_ALL

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_manage_stations)

        initViews()
        setupHeader()
        setupSearch()
        setupFilterPills()
        setupAddStation()
        setupBottomNav()
        refreshStationsUI()
    }

    override fun onResume() {
        super.onResume()
        AvatarStorageHelper.loadAdminAvatar(this, findViewById(R.id.iv_stations_profile))
        updateFilterPillsUI()
        refreshStationsUI()
    }

    private fun initViews() {
        etSearchStations = findViewById(R.id.et_search_stations)
        btnClearSearch = findViewById(R.id.btn_clear_station_search)
        pillAll = findViewById(R.id.pill_filter_all)
        pillBlue = findViewById(R.id.pill_filter_blue)
        pillRed = findViewById(R.id.pill_filter_red)
        pillGreen = findViewById(R.id.pill_filter_green)
        tvStatTotal = findViewById(R.id.tv_stat_total)
        tvStatActive = findViewById(R.id.tv_stat_active)
        tvStatInactive = findViewById(R.id.tv_stat_inactive)
        llStationsContainer = findViewById(R.id.ll_stations_container)
        btnAddNewStation = findViewById(R.id.btn_add_new_station)
    }

    private fun setupHeader() {
        findViewById<ImageView>(R.id.btn_stations_back)?.setOnClickListener {
            finish()
        }

        findViewById<TextView>(R.id.tv_admin_brand)?.setOnClickListener {
            navigateToAdminHome()
        }

        findViewById<FrameLayout>(R.id.fl_stations_bell)?.setOnClickListener {
            val intent = Intent(this, NotificationsActivity::class.java).apply {
                putExtra(NotificationsActivity.EXTRA_AUDIENCE, "ADMIN")
            }
            startActivity(intent)
        }

        findViewById<ImageView>(R.id.iv_stations_profile)?.setOnClickListener {
            Toast.makeText(this, "Logged in as Metro Administrator", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupSearch() {
        etSearchStations.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
                currentQuery = s?.toString()?.trim() ?: ""
                btnClearSearch.visibility = if (currentQuery.isNotEmpty()) View.VISIBLE else View.GONE
                loadStations()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnClearSearch.setOnClickListener {
            etSearchStations.setText("")
        }
    }

    private fun setupFilterPills() {
        val pillMap = listOf(
            pillAll to StationManager.LINE_ALL,
            pillBlue to StationManager.LINE_BLUE,
            pillRed to StationManager.LINE_RED,
            pillGreen to StationManager.LINE_GREEN
        )

        for ((pill, line) in pillMap) {
            pill.setOnClickListener {
                if (currentLineFilter != line) {
                    currentLineFilter = line
                    updateFilterPillsUI()
                    refreshStationsUI()
                }
            }
        }
        updateFilterPillsUI()
    }

    private fun updateFilterPillsUI() {
        val pillMap = listOf(
            pillAll to StationManager.LINE_ALL,
            pillBlue to StationManager.LINE_BLUE,
            pillRed to StationManager.LINE_RED,
            pillGreen to StationManager.LINE_GREEN
        )

        val isDark = AdminThemeHelper.isDarkModeEnabled(this)
        for ((pill, line) in pillMap) {
            val isSelected = currentLineFilter == line
            if (isSelected) {
                pill.background = ContextCompat.getDrawable(this, R.drawable.bg_station_filter_active)
                pill.backgroundTintList = null
                pill.setTextColor(Color.WHITE)
                pill.setTypeface(null, Typeface.BOLD)
            } else {
                pill.background = ContextCompat.getDrawable(this, R.drawable.bg_station_filter_inactive)
                pill.backgroundTintList = if (isDark) {
                    ColorStateList.valueOf(Color.parseColor("#273449"))
                } else null
                pill.setTextColor(Color.parseColor(if (isDark) "#94A3B8" else "#64748B"))
                pill.setTypeface(null, Typeface.NORMAL)
            }
        }
    }

    private fun setupAddStation() {
        btnAddNewStation.setOnClickListener {
            val intent = Intent(this, AdminAddStationActivity::class.java).apply {
                if (currentLineFilter != StationManager.LINE_ALL) {
                    putExtra(AdminAddStationActivity.EXTRA_DEFAULT_LINE, currentLineFilter)
                }
            }
            startActivity(intent)
        }
    }

    private fun openEditStation(station: StationModel) {
        val intent = Intent(this, AdminAddStationActivity::class.java).apply {
            putExtra(AdminAddStationActivity.EXTRA_STATION_ID, station.id)
        }
        startActivity(intent)
    }

    private fun refreshStationsUI() {
        updateStats()
        loadStations()
        AdminThemeHelper.applyTheme(this)
    }

    private fun updateStats() {
        tvStatTotal.text = StationManager.getTotalCount(currentLineFilter).toString()
        tvStatActive.text = StationManager.getActiveCount(currentLineFilter).toString()
        tvStatInactive.text = StationManager.getInactiveCount(currentLineFilter).toString()
    }

    private fun loadStations() {
        llStationsContainer.removeAllViews()
        val stations = StationManager.getStations(currentQuery, currentLineFilter)
        val inflater = LayoutInflater.from(this)

        if (stations.isEmpty()) {
            val emptyTv = TextView(this).apply {
                text = if (currentQuery.isNotEmpty()) {
                    "No stations found matching '$currentQuery'"
                } else {
                    "No stations found on this line"
                }
                textSize = 14f
                setTextColor(Color.parseColor("#64748B"))
                setPadding(24, 48, 24, 48)
                gravity = Gravity.CENTER
            }
            llStationsContainer.addView(emptyTv)
            return
        }

        val dividerColor = Color.parseColor("#EFE0DC")
        val dividerMarginPx = (16 * resources.displayMetrics.density).toInt()

        stations.forEachIndexed { index, station ->
            val rowView = inflater.inflate(R.layout.item_admin_station_row, llStationsContainer, false)

            val dotView = rowView.findViewById<View>(R.id.view_station_line_dot)
            val tvName = rowView.findViewById<TextView>(R.id.tv_station_name)
            val tvMeta = rowView.findViewById<TextView>(R.id.tv_station_meta)
            val tvStatus = rowView.findViewById<TextView>(R.id.tv_station_status)
            val btnEdit = rowView.findViewById<ImageView>(R.id.btn_edit_station)
            val btnDelete = rowView.findViewById<ImageView>(R.id.btn_delete_station)

            tvName.text = station.name
            tvMeta.text = "${station.code} · ${station.type}"
            dotView.backgroundTintList = ColorStateList.valueOf(getLineDotColor(station.line))

            if (station.isActive) {
                tvStatus.text = "ACTIVE"
                tvStatus.setTextColor(Color.parseColor("#16A34A"))
                tvStatus.background = ContextCompat.getDrawable(this, R.drawable.bg_badge_completed)
            } else {
                tvStatus.text = "INACTIVE"
                tvStatus.setTextColor(Color.parseColor("#64748B"))
                tvStatus.background = ContextCompat.getDrawable(this, R.drawable.bg_badge_inactive_grey)
            }

            btnEdit.setOnClickListener {
                openEditStation(station)
            }

            btnDelete.setOnClickListener {
                showDeleteConfirmDialog(station)
            }

            rowView.setOnClickListener {
                showStationDetailsDialog(station)
            }

            llStationsContainer.addView(rowView)

            if (index < stations.lastIndex) {
                val divider = View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        (1 * resources.displayMetrics.density).toInt().coerceAtLeast(1)
                    ).apply {
                        marginStart = dividerMarginPx
                        marginEnd = dividerMarginPx
                    }
                    setBackgroundColor(dividerColor)
                }
                llStationsContainer.addView(divider)
            }
        }
    }

    private fun getLineDotColor(line: String): Int {
        return when (line) {
            StationManager.LINE_RED -> Color.parseColor("#EF4444")
            StationManager.LINE_GREEN -> Color.parseColor("#16A34A")
            else -> Color.parseColor("#004B8D")
        }
    }

    private fun showStationDetailsDialog(station: StationModel) {
        val statusText = if (station.isActive) "Active (Operational)" else "Inactive (Maintenance)"
        val toggleLabel = if (station.isActive) "Mark Inactive" else "Mark Active"

        val facilities = buildList {
            if (station.hasParking) add("Parking")
            if (station.hasLift) add("Lift Access")
            if (station.hasEscalator) add("Escalator")
            if (station.hasRestroom) add("Restroom")
            if (station.hasTicketCounter) add("Ticket Counter")
        }.ifEmpty { listOf("None") }.joinToString(", ")

        val locationLine = if (station.address.isNotEmpty()) "\nAddress: ${station.address}" else ""
        val coordsLine = if (station.latitude.isNotEmpty() && station.longitude.isNotEmpty()) {
            "\nCoordinates: ${station.latitude}, ${station.longitude}"
        } else {
            ""
        }

        MetroDialogHelper.showMessage(
            context = this,
            title = "${station.name} (${station.code})",
            subtitle = "${station.line} • ${station.type}",
            message = "Corridor: ${station.line}\n" +
                "Station Type: ${station.type}\n" +
                "Status: $statusText\n" +
                "Facilities: $facilities" +
                locationLine +
                coordsLine,
            positiveText = "Edit",
            neutralText = toggleLabel,
            negativeText = "Close",
            tone = if (station.isActive) MetroDialogHelper.Tone.INFO else MetroDialogHelper.Tone.WARNING,
            iconRes = R.drawable.ic_train,
            onPositive = { openEditStation(station) },
            onNeutral = {
                StationManager.updateStation(
                    id = station.id,
                    name = station.name,
                    code = station.code,
                    line = station.line,
                    type = station.type,
                    isActive = !station.isActive
                )
                refreshStationsUI()
                val newState = if (!station.isActive) "Active" else "Inactive"
                Toast.makeText(this, "${station.name} marked $newState", Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun showDeleteConfirmDialog(station: StationModel) {
        MetroDialogHelper.showMessage(
            context = this,
            title = "Delete Station",
            message = "Are you sure you want to remove ${station.name} (${station.code}) from ${station.line}?",
            positiveText = "Delete",
            negativeText = "Cancel",
            tone = MetroDialogHelper.Tone.DANGER,
            iconRes = R.drawable.ic_trash_delete,
            onPositive = {
                StationManager.deleteStation(station.id)
                Toast.makeText(this, "Station ${station.name} deleted", Toast.LENGTH_SHORT).show()
                refreshStationsUI()
            }
        )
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
