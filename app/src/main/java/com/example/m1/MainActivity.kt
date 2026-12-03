package com.example.m1

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment

/**
 * MainActivity
 * Central Single-Activity container hosting the 4 primary app Fragments:
 * 1. HomeFragment (Dashboard & Quick Actions)
 * 2. TicketsFragment (Active & Past Tickets)
 * 3. MapFragment (Live Ahmedabad Metro Route Map)
 * 4. ProfileFragment (User Profile & Account Settings)
 *
 * Provides persistent bottom navigation, smooth tab switching, and back-stack handling.
 */
class MainActivity : AppCompatActivity() {

    private val homeFragment by lazy { HomeFragment() }
    private val ticketsFragment by lazy { TicketsFragment() }
    private val mapFragment by lazy { MapFragment() }
    private val profileFragment by lazy { ProfileFragment() }

    private var currentTabIndex = 0

    // Tab Views
    private lateinit var navHome: LinearLayout
    private lateinit var ivNavHome: ImageView
    private lateinit var tvNavHome: TextView

    private lateinit var navTickets: LinearLayout
    private lateinit var ivNavTickets: ImageView
    private lateinit var tvNavTickets: TextView

    private lateinit var navMap: LinearLayout
    private lateinit var ivNavMap: ImageView
    private lateinit var tvNavMap: TextView

    private lateinit var navProfile: LinearLayout
    private lateinit var ivNavProfile: ImageView
    private lateinit var tvNavProfile: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_home)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.home_root)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        initNavViews()
        setupBottomNavListeners()
        setupBackNavigation()
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun initNavViews() {
        navHome = findViewById(R.id.nav_home)
        ivNavHome = findViewById(R.id.iv_nav_home)
        tvNavHome = findViewById(R.id.tv_nav_home)

        navTickets = findViewById(R.id.nav_tickets)
        ivNavTickets = findViewById(R.id.iv_nav_tickets)
        tvNavTickets = findViewById(R.id.tv_nav_tickets)

        navMap = findViewById(R.id.nav_map)
        ivNavMap = findViewById(R.id.iv_nav_map)
        tvNavMap = findViewById(R.id.tv_nav_map)

        navProfile = findViewById(R.id.nav_profile)
        ivNavProfile = findViewById(R.id.iv_nav_profile)
        tvNavProfile = findViewById(R.id.tv_nav_profile)
    }

    private fun setupBottomNavListeners() {
        navHome.setOnClickListener { selectTab(0) }
        navTickets.setOnClickListener { selectTab(1) }
        navMap.setOnClickListener { selectTab(2) }
        navProfile.setOnClickListener { selectTab(3) }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // If on another tab, return to Home instead of exiting
                if (currentTabIndex != 0) {
                    selectTab(0)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    private fun handleIntent(intent: Intent?) {
        val targetTab = intent?.getStringExtra("TARGET_TAB")
        val selectTab = intent?.getStringExtra("SELECT_TAB")
        val isHistory = selectTab == "HISTORY"

        when (targetTab) {
            "TICKETS" -> selectTab(1, isHistory = isHistory)
            "MAP" -> selectTab(2)
            "PROFILE" -> selectTab(3)
            else -> selectTab(0)
        }
    }

    /**
     * Switches the active Fragment and updates bottom navigation styling.
     * @param index 0: Home, 1: Tickets, 2: Map, 3: Profile
     */
    fun selectTab(index: Int, isHistory: Boolean = false) {
        currentTabIndex = index

        val targetFragment: Fragment = when (index) {
            1 -> {
                if (isHistory) ticketsFragment.setInitialTab(true)
                ticketsFragment
            }
            2 -> mapFragment
            3 -> profileFragment
            else -> homeFragment
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, targetFragment)
            .commit()

        updateBottomNavUI(index)
    }

    override fun onResume() {
        super.onResume()
        UserThemeHelper.applyTheme(this)
        updateBottomNavUI(currentTabIndex)
        UserLanguageHelper.applyLanguage(this)
    }

    private fun updateBottomNavUI(selectedIndex: Int) {
        val isDark = UserThemeHelper.isDarkModeEnabled(this)
        val activeColor = Color.parseColor(if (isDark) "#60A5FA" else "#1A56C4")
        val inactiveColor = Color.parseColor(if (isDark) "#94A3B8" else "#AAAAAA")

        // Home Tab
        ivNavHome.imageTintList = ColorStateList.valueOf(if (selectedIndex == 0) activeColor else inactiveColor)
        tvNavHome.setTextColor(if (selectedIndex == 0) activeColor else inactiveColor)
        tvNavHome.typeface = if (selectedIndex == 0) Typeface.DEFAULT_BOLD else Typeface.DEFAULT

        // Tickets Tab
        ivNavTickets.imageTintList = ColorStateList.valueOf(if (selectedIndex == 1) activeColor else inactiveColor)
        tvNavTickets.setTextColor(if (selectedIndex == 1) activeColor else inactiveColor)
        tvNavTickets.typeface = if (selectedIndex == 1) Typeface.DEFAULT_BOLD else Typeface.DEFAULT

        // Map Tab
        ivNavMap.imageTintList = ColorStateList.valueOf(if (selectedIndex == 2) activeColor else inactiveColor)
        tvNavMap.setTextColor(if (selectedIndex == 2) activeColor else inactiveColor)
        tvNavMap.typeface = if (selectedIndex == 2) Typeface.DEFAULT_BOLD else Typeface.DEFAULT

        // Profile Tab
        ivNavProfile.imageTintList = ColorStateList.valueOf(if (selectedIndex == 3) activeColor else inactiveColor)
        tvNavProfile.setTextColor(if (selectedIndex == 3) activeColor else inactiveColor)
        tvNavProfile.typeface = if (selectedIndex == 3) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }
}