package com.example.m1.admin

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.cardview.widget.CardView
import com.example.m1.AvatarStorageHelper
import com.example.m1.LoginActivity
import com.example.m1.MetroDialogHelper
import com.example.m1.R
import com.example.m1.ValidationUtils
import com.example.m1.db.MetroDatabaseHelper
import com.google.android.material.button.MaterialButton
import de.hdodenhof.circleimageview.CircleImageView

/**
 * Admin Settings Activity
 * Manages Admin Profile, Photo Picker (Camera & Gallery), SMS Notifications, Dark Mode, Logout, and Navigation.
 */
class AdminSettingsActivity : AppCompatActivity() {

    private lateinit var etFullName: EditText
    private lateinit var etMobile: EditText
    private lateinit var btnSaveChanges: MaterialButton
    private lateinit var switchSms: SwitchCompat
    private lateinit var switchDarkMode: SwitchCompat
    private lateinit var ivAvatar: CircleImageView

    private var pendingCameraUri: Uri? = null

    private val takePhotoLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null && AvatarStorageHelper.saveAdminAvatarFromUri(this, uri)) {
            AvatarStorageHelper.loadAdminAvatar(this, ivAvatar)
            Toast.makeText(this, "Admin photo updated!", Toast.LENGTH_SHORT).show()
        }
    }

    private val pickGalleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null && AvatarStorageHelper.saveAdminAvatarFromUri(this, uri)) {
            AvatarStorageHelper.loadAdminAvatar(this, ivAvatar)
            Toast.makeText(this, "Admin photo updated!", Toast.LENGTH_SHORT).show()
        } else if (uri != null) {
            Toast.makeText(this, "Could not load selected image", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_settings)

        initViews()
        loadSavedSettings()
        setupHeader()
        setupProfileForm()
        setupToggles()
        setupManageStations()
        setupBottomNav()
    }

    private fun loadSavedSettings() {
        val db = MetroDatabaseHelper.getInstance(this)
        etFullName.setText(db.getAdminSetting(MetroDatabaseHelper.KEY_ADMIN_NAME, "Brij Nagvadiya"))
        etMobile.setText(db.getAdminSetting(MetroDatabaseHelper.KEY_ADMIN_MOBILE, "+91 97244 35691"))
        switchSms.isChecked = db.getAdminSetting(MetroDatabaseHelper.KEY_SMS_NOTIFICATIONS, "true").toBoolean()
        switchDarkMode.isChecked = db.getAdminSetting(MetroDatabaseHelper.KEY_DARK_MODE, "false").toBoolean()
        updateSwitchTracks()
    }

    private fun updateSwitchTracks() {
        val activeTrack = ColorStateList.valueOf(Color.parseColor("#00478F"))
        val inactiveTrack = ColorStateList.valueOf(Color.parseColor("#CBD5E1"))
        switchSms.trackTintList = if (switchSms.isChecked) activeTrack else inactiveTrack
        switchDarkMode.trackTintList = if (switchDarkMode.isChecked) activeTrack else inactiveTrack
    }

    override fun onResume() {
        super.onResume()
        AvatarStorageHelper.loadAdminAvatar(this, ivAvatar)
        val total = StationManager.getTotalCount()
        val active = StationManager.getActiveCount()
        findViewById<TextView>(R.id.tv_settings_stations_summary)?.text =
            "$total stations · $active active"
        AdminThemeHelper.applyTheme(this)
    }

    private fun initViews() {
        etFullName = findViewById(R.id.et_admin_full_name)
        etMobile = findViewById(R.id.et_admin_mobile)
        btnSaveChanges = findViewById(R.id.btn_save_changes)
        switchSms = findViewById(R.id.switch_sms_notifications)
        switchDarkMode = findViewById(R.id.switch_dark_mode)
        ivAvatar = findViewById(R.id.iv_settings_avatar)
    }

    private fun setupHeader() {
        // Brand click takes back to Admin Home
        findViewById<TextView>(R.id.tv_admin_brand)?.setOnClickListener {
            val intent = Intent(this, AdminActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            }
            startActivity(intent)
            finish()
        }

        // Logout Button Click
        findViewById<TextView>(R.id.btn_admin_logout)?.setOnClickListener {
            MetroDialogHelper.showMessage(
                context = this,
                title = "Confirm Logout",
                message = "Are you sure you want to log out of the Metro Admin Console?",
                positiveText = "Logout",
                negativeText = "Cancel",
                tone = MetroDialogHelper.Tone.DANGER,
                iconRes = R.drawable.ic_sign_out,
                onPositive = {
                    MetroDatabaseHelper.getInstance(this).setAdminLoggedIn(false)
                    Toast.makeText(this, "Logged out from Admin Console", Toast.LENGTH_SHORT).show()
                    val intent = Intent(this, LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    finish()
                }
            )
        }
    }

    private fun setupProfileForm() {
        // Avatar Click: Take Photo, Select Photo from Gallery, or Reset
        ivAvatar.setOnClickListener {
            val options = arrayOf("Take Photo", "Select Photo from Gallery", "Reset to Default Photo")
            MetroDialogHelper.showOptions(
                context = this,
                title = "Change Admin Photo",
                options = options,
                iconRes = R.drawable.ic_person_account
            ) { which ->
                when (which) {
                    0 -> {
                        val uri = AvatarStorageHelper.createTempCameraUri(this, "admin")
                        pendingCameraUri = uri
                        takePhotoLauncher.launch(uri)
                    }
                    1 -> pickGalleryLauncher.launch("image/*")
                    2 -> {
                        AvatarStorageHelper.resetAdminAvatar(this)
                        AvatarStorageHelper.loadAdminAvatar(this, ivAvatar)
                        Toast.makeText(this, "Admin photo reset to default", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        // Save Changes Button Click
        btnSaveChanges.setOnClickListener {
            val name = etFullName.text.toString().trim()
            val mobile = etMobile.text.toString().trim()

            if (!ValidationUtils.isValidPersonName(name)) {
                etFullName.error = "Enter a valid full name (at least 2 letters)"
                etFullName.requestFocus()
                return@setOnClickListener
            }
            if (!ValidationUtils.isValidIndianMobile(mobile)) {
                etMobile.error = "Enter a valid 10-digit Indian mobile number"
                etMobile.requestFocus()
                return@setOnClickListener
            }

            val formattedMobile = ValidationUtils.formatIndianDisplay(mobile)
            etMobile.setText(formattedMobile)
            val db = MetroDatabaseHelper.getInstance(this)
            db.setAdminSetting(MetroDatabaseHelper.KEY_ADMIN_NAME, name)
            db.setAdminSetting(MetroDatabaseHelper.KEY_ADMIN_MOBILE, formattedMobile)
            Toast.makeText(this, "Admin profile saved: $name ($formattedMobile)", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupToggles() {
        // SMS Notifications Toggle Click
        switchSms.setOnCheckedChangeListener { _, isChecked ->
            MetroDatabaseHelper.getInstance(this)
                .setAdminSetting(MetroDatabaseHelper.KEY_SMS_NOTIFICATIONS, isChecked.toString())
            updateSwitchTracks()
            val status = if (isChecked) "Enabled" else "Disabled"
            Toast.makeText(this, "SMS Notifications: $status", Toast.LENGTH_SHORT).show()
        }

        // Dark Mode Toggle Click -> persist and apply immediately across Admin Panel
        switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            MetroDatabaseHelper.getInstance(this)
                .setAdminSetting(MetroDatabaseHelper.KEY_DARK_MODE, isChecked.toString())
            updateSwitchTracks()
            AdminThemeHelper.applyTheme(this)
            val status = if (isChecked) "Enabled" else "Disabled"
            Toast.makeText(this, "Admin Dark Mode: $status", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupManageStations() {
        findViewById<CardView>(R.id.card_manage_metro_stations)?.setOnClickListener {
            startActivity(Intent(this, AdminManageStationsActivity::class.java))
        }
    }

    private fun setupBottomNav() {
        // Tab 1: Home
        findViewById<LinearLayout>(R.id.nav_admin_home)?.setOnClickListener {
            val intent = Intent(this, AdminActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            }
            startActivity(intent)
            finish()
        }

        // Tab 2: Users
        findViewById<LinearLayout>(R.id.nav_admin_users)?.setOnClickListener {
            val intent = Intent(this, AdminUsersActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            }
            startActivity(intent)
            finish()
        }

        // Tab 3: Settings (already here)
        findViewById<LinearLayout>(R.id.nav_admin_settings)?.setOnClickListener {
            // Already here
        }
    }
}
