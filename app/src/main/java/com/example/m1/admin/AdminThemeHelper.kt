package com.example.m1.admin

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.cardview.widget.CardView
import androidx.core.view.WindowCompat
import com.example.m1.R
import com.example.m1.db.MetroDatabaseHelper
import com.google.android.material.button.MaterialButton
import java.util.WeakHashMap

/**
 * Applies Light or Dark theme consistently across all Admin Panel activities
 * based on the persisted `admin_settings.dark_mode` value in SQLite.
 */
object AdminThemeHelper {

    private data class LightSnapshot(
        val bgColor: Int?,
        val bgTint: ColorStateList?,
        val cardBgColor: ColorStateList?,
        val textColors: ColorStateList?,
        val hintTextColors: ColorStateList?,
        val imageTint: ColorStateList?
    )

    private val snapshots = WeakHashMap<View, LightSnapshot>()

    private val DARK_BG_OUTER = Color.parseColor("#0B1120")
    private val DARK_BG_BODY = Color.parseColor("#111827")
    private val DARK_CARD_SURFACE = Color.parseColor("#1E293B")
    private val DARK_INPUT_SURFACE = Color.parseColor("#273449")
    private val DARK_NAV_PILL = Color.parseColor("#1E3A5F")
    private val DARK_DIVIDER = Color.parseColor("#334155")

    private val DARK_TEXT_PRIMARY = Color.parseColor("#F1F5F9")
    private val DARK_TEXT_SECONDARY = Color.parseColor("#94A3B8")
    private val DARK_BRAND_PURPLE = Color.parseColor("#A78BFA")
    private val DARK_LINK_BLUE = Color.parseColor("#60A5FA")

    fun isDarkModeEnabled(activity: Activity): Boolean {
        return MetroDatabaseHelper.getInstance(activity)
            .getAdminSetting(MetroDatabaseHelper.KEY_DARK_MODE, "false")
            .equals("true", ignoreCase = true)
    }

    fun applyTheme(activity: Activity) {
        val isDark = isDarkModeEnabled(activity)
        val root = activity.findViewById<View>(android.R.id.content) ?: return

        applyStatusBar(activity, isDark)
        traverseAndApply(root, isDark)
    }

    private fun applyStatusBar(activity: Activity, isDark: Boolean) {
        val window = activity.window
        window.statusBarColor = if (isDark) DARK_BG_OUTER else Color.parseColor("#DDE1E5")
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.isAppearanceLightStatusBars = !isDark
    }

    private fun captureIfNeeded(view: View): LightSnapshot {
        return snapshots.getOrPut(view) {
            LightSnapshot(
                bgColor = (view.background as? ColorDrawable)?.color,
                bgTint = view.backgroundTintList,
                cardBgColor = (view as? CardView)?.cardBackgroundColor,
                textColors = (view as? TextView)?.textColors,
                hintTextColors = (view as? EditText)?.hintTextColors,
                imageTint = (view as? ImageView)?.imageTintList
            )
        }
    }

    private fun traverseAndApply(view: View, isDark: Boolean) {
        val snap = captureIfNeeded(view)

        if (isDark) {
            applyDarkToView(view, snap)
        } else {
            restoreLightToView(view, snap)
        }

        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                traverseAndApply(view.getChildAt(i), isDark)
            }
        }
    }

    private fun restoreLightToView(view: View, snap: LightSnapshot) {
        if (view is CardView) {
            snap.cardBgColor?.let { view.setCardBackgroundColor(it) }
        } else if (snap.bgColor != null) {
            view.setBackgroundColor(snap.bgColor)
        } else if (view !is MaterialButton) {
            view.backgroundTintList = snap.bgTint
        }

        if (view is TextView && view !is MaterialButton) {
            snap.textColors?.let { view.setTextColor(it) }
        }
        if (view is EditText) {
            snap.hintTextColors?.let { view.setHintTextColor(it) }
        }
        if (view is ImageView) {
            view.imageTintList = snap.imageTint
        }
    }

    private fun applyDarkToView(view: View, snap: LightSnapshot) {
        // 1. CardView surfaces
        if (view is CardView) {
            val orig = snap.cardBgColor?.defaultColor
            when (orig) {
                Color.parseColor("#FFFFFF"),
                Color.parseColor("#F8FAFC") -> view.setCardBackgroundColor(DARK_CARD_SURFACE)
                Color.parseColor("#FEECEB"),
                Color.parseColor("#FAF2F0"),
                Color.parseColor("#FCEEEA"),
                Color.parseColor("#FBF1EF") -> view.setCardBackgroundColor(DARK_CARD_SURFACE)
                Color.parseColor("#004B8D") -> { /* Keep dark navy icon badge */ }
            }
        }

        // 2. Solid ColorDrawable backgrounds (root containers, headers, scroll bodies, dividers)
        if (snap.bgColor != null && view !is CardView && view !is MaterialButton) {
            when (snap.bgColor) {
                Color.parseColor("#DDE1E5"),
                Color.parseColor("#E6ECF2") -> view.setBackgroundColor(DARK_BG_OUTER)
                Color.parseColor("#FFFFFF"),
                Color.parseColor("#F8FAFC") -> {
                    val isBottomNav = view.id == R.id.bottom_admin_nav
                    view.setBackgroundColor(if (isBottomNav) DARK_BG_OUTER else DARK_BG_BODY)
                }
                Color.parseColor("#EFE0DC"),
                Color.parseColor("#E2E8F0"),
                Color.parseColor("#F4F4F6") -> view.setBackgroundColor(DARK_DIVIDER)
            }
        }

        // 3. Shape drawable containers & inactive pills/inputs (skip buttons, status dots, switches)
        if (snap.bgColor == null && view !is CardView && view !is MaterialButton && view !is SwitchCompat) {
            when (view.id) {
                R.id.ll_admin_header,
                R.id.bottom_admin_nav -> view.setBackgroundColor(DARK_BG_OUTER)
            }

            // Tint light input/card drawables without affecting colored badges/dots
            val isLightInputOrCard = view is EditText ||
                view.id == R.id.btn_stations_back ||
                view.id == R.id.btn_add_station_back ||
                view.id == R.id.iv_admin_login_back ||
                view.id == R.id.btn_tickets_back ||
                view.id == R.id.btn_revenue_back ||
                view.id == R.id.btn_notifications_back ||
                view.id == R.id.btn_filter_users ||
                view.id == R.id.btn_page_prev ||
                view.id == R.id.btn_page_next ||
                view.id == R.id.card_completed_tickets ||
                view.id == R.id.card_pending_tickets ||
                view.id == R.id.card_cancelled_tickets ||
                view.id == R.id.card_breakdown_upi ||
                view.id == R.id.card_breakdown_cash ||
                view.id == R.id.card_breakdown_card ||
                view.id == R.id.btn_edit_user ||
                view.id == R.id.btn_edit_station

            if (isLightInputOrCard) {
                view.backgroundTintList = ColorStateList.valueOf(DARK_INPUT_SURFACE)
            } else if (isPeachOrWhiteParentContainer(view)) {
                view.backgroundTintList = ColorStateList.valueOf(DARK_CARD_SURFACE)
            } else if (isWhiteSearchContainer(view)) {
                view.backgroundTintList = ColorStateList.valueOf(DARK_INPUT_SURFACE)
            } else if (isNavActivePill(view)) {
                view.backgroundTintList = ColorStateList.valueOf(DARK_NAV_PILL)
            }
        }

        // 4. TextView / EditText text colors
        if (view is TextView && view !is MaterialButton) {
            val origColor = snap.textColors?.defaultColor
            when (origColor) {
                Color.parseColor("#0F172A"),
                Color.parseColor("#1E293B"),
                Color.parseColor("#1A1A2E"),
                Color.parseColor("#334155") -> view.setTextColor(DARK_TEXT_PRIMARY)
                Color.parseColor("#64748B"),
                Color.parseColor("#475569"),
                Color.parseColor("#888888") -> view.setTextColor(DARK_TEXT_SECONDARY)
                Color.parseColor("#7C3AED"),
                Color.parseColor("#5B5CE6") -> view.setTextColor(DARK_BRAND_PURPLE)
                Color.parseColor("#1D4ED8"),
                Color.parseColor("#0057B7"),
                Color.parseColor("#004B8D") -> {
                    // Keep white text on active blue pills; brighten dark blue links/labels
                    if (origColor != Color.WHITE) {
                        view.setTextColor(DARK_LINK_BLUE)
                    }
                }
            }
        }

        if (view is EditText) {
            view.setTextColor(DARK_TEXT_PRIMARY)
            view.setHintTextColor(DARK_TEXT_SECONDARY)
        }

        // 5. ImageView icon tints
        if (view is ImageView) {
            val origTint = snap.imageTint?.defaultColor
            when (origTint) {
                Color.parseColor("#0F172A"),
                Color.parseColor("#1E293B"),
                Color.parseColor("#334155"),
                Color.parseColor("#475569"),
                Color.parseColor("#64748B") -> view.imageTintList = ColorStateList.valueOf(DARK_TEXT_PRIMARY)
                Color.parseColor("#1D4ED8"),
                Color.parseColor("#0057B7"),
                Color.parseColor("#004B8D"),
                Color.parseColor("#00478F") -> view.imageTintList = ColorStateList.valueOf(DARK_LINK_BLUE)
                Color.parseColor("#94A3B8") -> view.imageTintList = ColorStateList.valueOf(DARK_TEXT_SECONDARY)
            }
        }
    }

    private fun isNavActivePill(view: View): Boolean {
        val parent = view.parent as? View ?: return false
        return parent.id == R.id.nav_admin_home ||
            parent.id == R.id.nav_admin_users ||
            parent.id == R.id.nav_admin_settings
    }

    private fun isPeachOrWhiteParentContainer(view: View): Boolean {
        if (view !is ViewGroup) return false
        val parent = view.parent as? View ?: return false
        // Summary cards row on Manage Stations (TOTAL/ACTIVE/INACTIVE) or System Settings
        if (view.findViewById<View>(R.id.tv_stat_total) != null ||
            view.findViewById<View>(R.id.tv_stat_active) != null ||
            view.findViewById<View>(R.id.tv_stat_inactive) != null
        ) {
            return true
        }
        return parent.id == R.id.scroll_stations_body && view.background != null
    }

    private fun isWhiteSearchContainer(view: View): Boolean {
        if (view !is ViewGroup) return false
        return view.findViewById<EditText>(R.id.et_search_stations) != null ||
            view.findViewById<EditText>(R.id.et_search_users) != null ||
            view.findViewById<EditText>(R.id.et_admin_phone) != null ||
            view.findViewById<View>(R.id.spinner_metro_line) != null ||
            view.findViewById<View>(R.id.btn_type_underground) != null
    }
}
