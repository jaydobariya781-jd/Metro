package com.example.m1

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import com.example.m1.db.MetroDatabaseHelper

/**
 * User Settings Activity
 * Matches the passenger app settings screen with interactive Account management,
 * Notification toggles, Privacy & Location services, General preferences (Language & Theme),
 * Sign Out flow, and bottom navigation.
 */
class SettingsActivity : AppCompatActivity() {

    private lateinit var tvProfileTitle: TextView
    private lateinit var tvProfileSub: TextView
    private lateinit var switchPush: SwitchCompat
    private lateinit var switchSms: SwitchCompat
    private lateinit var tvLocationMode: TextView
    private lateinit var tvSelectedLanguage: TextView

    // Theme toggle components
    private lateinit var layoutThemeToggle: LinearLayout
    private lateinit var flThemeSun: FrameLayout
    private lateinit var flThemeMoon: FrameLayout
    private lateinit var ivThemeSun: ImageView
    private lateinit var ivThemeMoon: ImageView

    private var isDarkMode = false
    private var isPushEnabled = true
    private var isSmsEnabled = true
    private var locationMode = "Always"
    private var selectedLanguage = "English (US)"
    private var userName = "Rahul Sharma"
    private var userPhone = "+91 98765 43210"

    private var pendingLocationMode: String = UserLocationHelper.MODE_ALWAYS

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val fineGranted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            activateLocationMode(pendingLocationMode)
        } else {
            applyLocationModeState(UserLocationHelper.MODE_NEVER)
            val permanentlyDenied = !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) &&
                !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (permanentlyDenied) {
                MetroDialogHelper.showMessage(
                    context = this,
                    title = "Location Permission",
                    message = "Location permission was denied. Enable it from Android App Settings to use 'Always' or 'While Using the App'.",
                    positiveText = "Open App Settings",
                    negativeText = "Keep Never",
                    tone = MetroDialogHelper.Tone.WARNING,
                    iconRes = R.drawable.ic_near_me_nav,
                    onPositive = {
                        startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", packageName, null)
                            }
                        )
                    }
                )
            } else {
                Toast.makeText(
                    this,
                    "Location permission denied. Set to 'Never'.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        loadPreferences()
        initViews()
        setupHeader()
        setupAccountSection()
        setupNotificationSection()
        setupPrivacySection()
        setupGeneralSection()
        setupSignOut()
        setupBottomNav()
    }

    private fun loadPreferences() {
        val db = MetroDatabaseHelper.getInstance(this)
        userName = db.getPassengerPref(MetroDatabaseHelper.PREF_USER_NAME, "Rahul Sharma")
        userPhone = TicketManager.getUserPhone(this).ifEmpty {
            db.getPassengerPref(MetroDatabaseHelper.PREF_USER_PHONE, "+91 98765 43210")
        }
        isPushEnabled = db.getPassengerPref(MetroDatabaseHelper.PREF_PUSH_NOTIFICATIONS, "true").toBoolean()
        isSmsEnabled = db.getPassengerPref(MetroDatabaseHelper.PREF_SMS_ALERTS, "true").toBoolean()
        locationMode = db.getPassengerPref(MetroDatabaseHelper.PREF_LOCATION_MODE, "Always")
        selectedLanguage = db.getPassengerPref(MetroDatabaseHelper.PREF_LANGUAGE, "English (US)")
        isDarkMode = db.getPassengerPref(MetroDatabaseHelper.PREF_DARK_THEME, "false").toBoolean()
    }

    private fun initViews() {
        tvProfileTitle = findViewById(R.id.tv_settings_profile_name)
        tvProfileSub = findViewById(R.id.tv_settings_profile_sub)
        switchPush = findViewById(R.id.switch_push_notifications)
        switchSms = findViewById(R.id.switch_sms_alerts)
        tvLocationMode = findViewById(R.id.tv_location_mode)
        tvSelectedLanguage = findViewById(R.id.tv_selected_language)

        layoutThemeToggle = findViewById(R.id.layout_theme_toggle)
        flThemeSun = findViewById(R.id.fl_theme_sun)
        flThemeMoon = findViewById(R.id.fl_theme_moon)
        ivThemeSun = findViewById(R.id.iv_theme_sun)
        ivThemeMoon = findViewById(R.id.iv_theme_moon)

        tvProfileSub.text = "$userName • $userPhone"
        switchPush.isChecked = isPushEnabled
        switchSms.isChecked = isSmsEnabled
        tvLocationMode.text = locationMode
        tvSelectedLanguage.text = selectedLanguage
        updateThemeUI(isDarkMode)
    }

    private fun setupHeader() {
        // Back Button
        findViewById<ImageView>(R.id.btn_settings_back)?.setOnClickListener {
            finish()
        }

        // Title Click
        findViewById<TextView>(R.id.tv_settings_title)?.setOnClickListener {
            Toast.makeText(this, "Ahmedabad Metro • Passenger Settings", Toast.LENGTH_SHORT).show()
        }

        // Help Button (?)
        findViewById<ImageView>(R.id.btn_settings_help)?.setOnClickListener {
            MetroDialogHelper.showMessage(
                context = this,
                title = "Settings Help & FAQ",
                message = "• Profile Information: Update your name, phone number, and metro card link.\n\n" +
                    "• Push Notifications: Instant train schedule updates, line delays, and gate status.\n\n" +
                    "• SMS Alerts: Receive weekly journey receipts and summary statements.\n\n" +
                    "• Location Services: Detects nearest Ahmedabad Metro station automatically.\n\n" +
                    "• 24x7 Customer Support: 1800-419-4454",
                positiveText = "Helpline",
                negativeText = "Close",
                iconRes = R.drawable.ic_help_circle,
                onPositive = {
                    Toast.makeText(this, "Calling Metro Helpline: 1800-419-4454", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    private fun setupAccountSection() {
        findViewById<CardView>(R.id.card_profile_info)?.setOnClickListener {
            val layout = MetroDialogHelper.createFormContainer(this)
            val etName = MetroDialogHelper.createInput(this, "Full Name", userName)
            val etPhone = MetroDialogHelper.createInput(
                this,
                "Phone Number",
                userPhone,
                android.text.InputType.TYPE_CLASS_PHONE
            )

            layout.addView(MetroDialogHelper.createLabel(this, "Full Name", topMarginDp = 2))
            layout.addView(etName)
            layout.addView(MetroDialogHelper.createLabel(this, "Phone Number", topMarginDp = 6))
            layout.addView(etPhone)

            MetroDialogHelper.showCustomForm(
                context = this,
                title = "Edit Profile Information",
                contentView = layout,
                positiveText = "Save",
                negativeText = "Cancel",
                iconRes = R.drawable.ic_person_account,
                onValidatePositive = { dialog ->
                    val newName = etName.text.toString().trim()
                    val newPhoneRaw = etPhone.text.toString().trim()

                    if (newName.length < 2 || !ValidationUtils.isValidPersonName(newName)) {
                        etName.error = "Enter a valid full name (at least 2 letters)"
                        etName.requestFocus()
                        return@showCustomForm
                    }

                    if (!ValidationUtils.isValidIndianMobile(newPhoneRaw)) {
                        etPhone.error = "Enter a valid 10-digit Indian mobile number"
                        etPhone.requestFocus()
                        return@showCustomForm
                    }

                    val formattedDisplayPhone = ValidationUtils.formatIndianDisplay(newPhoneRaw)
                    val e164Phone = ValidationUtils.formatIndianE164(newPhoneRaw)

                    userName = newName
                    userPhone = formattedDisplayPhone
                    val db = MetroDatabaseHelper.getInstance(this)
                    db.setPassengerPref(MetroDatabaseHelper.PREF_USER_NAME, userName)
                    db.setPassengerPref(MetroDatabaseHelper.PREF_USER_PHONE, userPhone)
                    TicketManager.setLoggedIn(this, e164Phone)

                    getSharedPreferences("user_settings_prefs", MODE_PRIVATE)
                        .edit()
                        .putString("user_name", userName)
                        .putString("user_phone", userPhone)
                        .apply()

                    tvProfileSub.text = "$userName • $userPhone"
                    Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                }
            )
        }
    }

    private fun setupNotificationSection() {
        // Push Switch
        switchPush.setOnCheckedChangeListener { _, isChecked ->
            MetroDatabaseHelper.getInstance(this)
                .setPassengerPref(MetroDatabaseHelper.PREF_PUSH_NOTIFICATIONS, isChecked.toString())
            val msg = if (isChecked) {
                "Push Notifications enabled (Real-time delay alerts ON)"
            } else {
                "Push Notifications disabled"
            }
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }

        // Tap entire push row to toggle
        findViewById<RelativeLayout>(R.id.row_push_notifications)?.setOnClickListener {
            switchPush.isChecked = !switchPush.isChecked
        }

        // SMS Switch
        switchSms.setOnCheckedChangeListener { _, isChecked ->
            MetroDatabaseHelper.getInstance(this)
                .setPassengerPref(MetroDatabaseHelper.PREF_SMS_ALERTS, isChecked.toString())
            val msg = if (isChecked) {
                "SMS Alerts enabled (Weekly summaries sent to $userPhone)"
            } else {
                "SMS Alerts disabled"
            }
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }

        // Tap entire SMS row to toggle
        findViewById<RelativeLayout>(R.id.row_sms_alerts)?.setOnClickListener {
            switchSms.isChecked = !switchSms.isChecked
        }
    }

    private fun setupPrivacySection() {
        val locationOptions = arrayOf(
            UserLocationHelper.MODE_ALWAYS,
            UserLocationHelper.MODE_WHILE_USING,
            UserLocationHelper.MODE_NEVER
        )

        findViewById<CardView>(R.id.card_location_services)?.setOnClickListener {
            val currentSelected = locationOptions.indexOf(locationMode).let {
                if (it >= 0) it else 0
            }
            val displayOptions = locationOptions.map {
                UserLanguageHelper.localizeString(this, it)
            }.toTypedArray()

            MetroDialogHelper.showSingleChoice(
                context = this,
                title = "Location Services",
                options = locationOptions,
                selectedIndex = currentSelected,
                iconRes = R.drawable.ic_near_me_nav
            ) { which ->
                val chosen = locationOptions[which]
                if (chosen == UserLocationHelper.MODE_NEVER) {
                    applyLocationModeState(UserLocationHelper.MODE_NEVER)
                    Toast.makeText(
                        this,
                        "Location Services disabled ('Never')",
                        Toast.LENGTH_SHORT
                    ).show()
                } else if (UserLocationHelper.hasSystemPermission(this)) {
                    activateLocationMode(chosen)
                } else {
                    pendingLocationMode = chosen
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            }
        }
    }

    private fun applyLocationModeState(mode: String) {
        locationMode = mode
        UserLocationHelper.setLocationMode(this, mode)
        tvLocationMode.text = mode
        UserLanguageHelper.applyLanguage(this)
    }

    private fun activateLocationMode(mode: String) {
        applyLocationModeState(mode)
        if (!UserLocationHelper.isDeviceLocationEnabled(this)) {
            MetroDialogHelper.showMessage(
                context = this,
                title = "Device GPS is Off",
                message = "Your phone's Location/GPS toggle is currently turned off. Turn on Location in system settings to detect your nearest Ahmedabad Metro station.",
                positiveText = "Turn On GPS",
                negativeText = "Later",
                tone = MetroDialogHelper.Tone.WARNING,
                iconRes = R.drawable.ic_near_me_nav,
                onPositive = {
                    startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                }
            )
            return
        }

        Toast.makeText(this, "Location access set to '$mode' • Detecting GPS...", Toast.LENGTH_SHORT).show()
        UserLocationHelper.fetchCurrentLocation(this) { latLng ->
            if (isFinishing || isDestroyed) return@fetchCurrentLocation
            if (latLng != null) {
                val nearest = UserLocationHelper.findNearestStation(latLng)
                if (nearest != null) {
                    val (station, km) = nearest
                    Toast.makeText(
                        this,
                        "GPS Active ✓ Nearest station: ${station.name} (${"%.1f".format(km)} km)",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun setupGeneralSection() {
        // Language Selection
        val languageOptions = arrayOf(
            "English (US)",
            "English (IN)",
            "Gujarati (ગુજરાતી)",
            "Hindi (हिन्दी)"
        )

        findViewById<RelativeLayout>(R.id.row_language)?.setOnClickListener {
            val currentSelected = languageOptions.indexOf(selectedLanguage).let {
                if (it >= 0) it else 0
            }

            MetroDialogHelper.showSingleChoice(
                context = this,
                title = "Select App Language",
                options = languageOptions,
                selectedIndex = currentSelected,
                iconRes = R.drawable.ic_globe_lang
            ) { which ->
                val chosenLang = languageOptions[which]
                selectedLanguage = chosenLang
                tvSelectedLanguage.text = chosenLang
                MetroDatabaseHelper.getInstance(this)
                    .setPassengerPref(MetroDatabaseHelper.PREF_LANGUAGE, chosenLang)
                getSharedPreferences("user_settings_prefs", MODE_PRIVATE)
                    .edit()
                    .putString("language", chosenLang)
                    .apply()
                UserLanguageHelper.applyLanguage(this)
                val msg = when (UserLanguageHelper.getLangCode(this)) {
                    UserLanguageHelper.Lang.GU -> "ભાષા $chosenLang પર બદલાઈ ગઈ"
                    UserLanguageHelper.Lang.HI -> "भाषा $chosenLang में बदली गई"
                    else -> "Language changed to $chosenLang"
                }
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }

        // Theme Toggle Pill Click (support direct Sun/Moon selection + row toggle)
        flThemeSun.setOnClickListener {
            setThemeDarkMode(false)
        }
        flThemeMoon.setOnClickListener {
            setThemeDarkMode(true)
        }
        layoutThemeToggle.setOnClickListener {
            setThemeDarkMode(!isDarkMode)
        }
        findViewById<RelativeLayout>(R.id.row_theme)?.setOnClickListener {
            setThemeDarkMode(!isDarkMode)
        }
    }

    override fun onResume() {
        super.onResume()
        isDarkMode = UserThemeHelper.isDarkModeEnabled(this)
        selectedLanguage = UserLanguageHelper.getSelectedLanguage(this)
        locationMode = UserLocationHelper.getLocationMode(this)
        if (locationMode != UserLocationHelper.MODE_NEVER && !UserLocationHelper.hasSystemPermission(this)) {
            locationMode = UserLocationHelper.MODE_NEVER
            UserLocationHelper.setLocationMode(this, UserLocationHelper.MODE_NEVER)
        }
        tvLocationMode.text = locationMode
        tvSelectedLanguage.text = selectedLanguage
        updateThemeUI(isDarkMode)
        UserThemeHelper.applyTheme(this)
        UserLanguageHelper.applyLanguage(this)
    }

    private fun setThemeDarkMode(dark: Boolean) {
        if (isDarkMode == dark) {
            updateThemeUI(dark)
            UserThemeHelper.applyTheme(this)
            return
        }
        isDarkMode = dark
        MetroDatabaseHelper.getInstance(this)
            .setPassengerPref(MetroDatabaseHelper.PREF_DARK_THEME, isDarkMode.toString())
        getSharedPreferences("user_settings_prefs", MODE_PRIVATE)
            .edit()
            .putBoolean("dark_theme", isDarkMode)
            .apply()

        updateThemeUI(isDarkMode)
        UserThemeHelper.applyTheme(this)

        val modeName = if (isDarkMode) "Dark Mode" else "Light Mode"
        Toast.makeText(this, "Theme switched to $modeName", Toast.LENGTH_SHORT).show()
    }

    private fun updateThemeUI(dark: Boolean) {
        if (dark) {
            // Moon active
            flThemeMoon.background = ContextCompat.getDrawable(this, R.drawable.bg_theme_moon_active)
            ivThemeMoon.setColorFilter(Color.WHITE)

            // Sun inactive
            flThemeSun.background = null
            ivThemeSun.setColorFilter(Color.parseColor("#94A3B8"))
        } else {
            // Sun active
            flThemeSun.background = ContextCompat.getDrawable(this, R.drawable.bg_theme_sun_active)
            ivThemeSun.setColorFilter(Color.parseColor("#F59E0B"))

            // Moon inactive
            flThemeMoon.background = null
            ivThemeMoon.setColorFilter(Color.parseColor("#94A3B8"))
        }
    }

    private fun setupSignOut() {
        findViewById<LinearLayout>(R.id.btn_sign_out)?.setOnClickListener {
            MetroDialogHelper.showMessage(
                context = this,
                title = "Sign Out",
                message = "Are you sure you want to sign out from Ahmedabad Metro App?",
                positiveText = "Sign Out",
                negativeText = "Cancel",
                tone = MetroDialogHelper.Tone.DANGER,
                iconRes = R.drawable.ic_sign_out,
                onPositive = {
                    TicketManager.logout(this)
                    Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show()

                    val intent = Intent(this, LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    finish()
                }
            )
        }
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
