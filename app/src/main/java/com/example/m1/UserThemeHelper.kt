package com.example.m1

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.cardview.widget.CardView
import androidx.core.view.WindowCompat
import com.example.m1.db.MetroDatabaseHelper
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.material.button.MaterialButton
import de.hdodenhof.circleimageview.CircleImageView
import java.util.WeakHashMap

/**
 * Applies Light or Dark theme consistently across all Passenger (User) activities and fragments
 * based on the persisted `passenger_prefs.dark_theme` preference in SQLite.
 * Keeps Admin screens independent (managed by AdminThemeHelper).
 */
object UserThemeHelper {

    private data class LightSnapshot(
        val bgColor: Int?,
        val bgTint: ColorStateList?,
        val cardBgColor: ColorStateList?,
        val textColors: ColorStateList?,
        val hintTextColors: ColorStateList?,
        val imageTint: ColorStateList?
    )

    private val snapshots = WeakHashMap<View, LightSnapshot>()

    private val DARK_BG_MAIN = Color.parseColor("#0F172A")
    private val DARK_NAV_SURFACE = Color.parseColor("#162033")
    private val DARK_CARD_SURFACE = Color.parseColor("#1E293B")
    private val DARK_INPUT_SURFACE = Color.parseColor("#273449")
    private val DARK_TAB_ACTIVE = Color.parseColor("#1D3557")
    private val DARK_DIVIDER = Color.parseColor("#334155")
    private val DARK_SIGN_OUT_BG = Color.parseColor("#2B1921")

    private val DARK_TEXT_PRIMARY = Color.parseColor("#F1F5F9")
    private val DARK_TEXT_SECONDARY = Color.parseColor("#94A3B8")
    private val DARK_BLUE_ACCENT = Color.parseColor("#60A5FA")
    private val DARK_PURPLE_ACCENT = Color.parseColor("#A78BFA")

    private val LIGHT_SCREEN_BGS = setOf(
        Color.parseColor("#F2F4F7"),
        Color.parseColor("#F5F7FA"),
        Color.parseColor("#F8F9FB"),
        Color.parseColor("#F8FAFC"),
        Color.parseColor("#FAFAFC"),
        Color.parseColor("#F0F0F0")
    )

    private val LIGHT_CARD_BGS = setOf(
        Color.parseColor("#FFFFFF"),
        Color.parseColor("#F8F9FB"),
        Color.parseColor("#F8FAFC"),
        Color.parseColor("#FAFAFC"),
        Color.parseColor("#F5F7FA"),
        Color.parseColor("#F2F4F7")
    )

    private val LIGHT_SUBSURFACE_BGS = setOf(
        Color.parseColor("#E5E8EE"),
        Color.parseColor("#E8EBF0"),
        Color.parseColor("#F1F5F9"),
        Color.parseColor("#F4F4F6")
    )

    private val LIGHT_DIVIDER_BGS = setOf(
        Color.parseColor("#E0E0E0"),
        Color.parseColor("#E5E8EE"),
        Color.parseColor("#E8EBF0"),
        Color.parseColor("#EEEEEE"),
        Color.parseColor("#DDDDDD"),
        Color.parseColor("#F1F5F9"),
        Color.parseColor("#F4F4F6")
    )

    private val LIGHT_PRIMARY_TEXT = setOf(
        Color.parseColor("#0F172A"),
        Color.parseColor("#1A1A2E"),
        Color.parseColor("#1E293B"),
        Color.parseColor("#333333"),
        Color.parseColor("#334155"),
        Color.parseColor("#4A4E5A"),
        Color.BLACK
    )

    private val LIGHT_SECONDARY_TEXT = setOf(
        Color.parseColor("#475569"),
        Color.parseColor("#555555"),
        Color.parseColor("#64748B"),
        Color.parseColor("#667085"),
        Color.parseColor("#757575"),
        Color.parseColor("#777777"),
        Color.parseColor("#888888"),
        Color.parseColor("#94A3B8"),
        Color.parseColor("#AAAAAA")
    )

    private val LIGHT_BLUE_ACCENT = setOf(
        Color.parseColor("#1A56C4"),
        Color.parseColor("#1565C0"),
        Color.parseColor("#0052CC"),
        Color.parseColor("#0057B7"),
        Color.parseColor("#2563EB"),
        Color.parseColor("#004B8D")
    )

    private val LIGHT_PURPLE_ACCENT = setOf(
        Color.parseColor("#5B5CE6"),
        Color.parseColor("#6366F1"),
        Color.parseColor("#7C3AED"),
        Color.parseColor("#9333EA")
    )

    private val DARK_MAP_STYLE_JSON = """
        [
          {"elementType":"geometry","stylers":[{"color":"#1d2c4d"}]},
          {"elementType":"labels.text.fill","stylers":[{"color":"#8ec3b9"}]},
          {"elementType":"labels.text.stroke","stylers":[{"color":"#1a3646"}]},
          {"featureType":"administrative.country","elementType":"geometry.stroke","stylers":[{"color":"#4b6878"}]},
          {"featureType":"landscape.man_made","elementType":"geometry.stroke","stylers":[{"color":"#334e87"}]},
          {"featureType":"landscape.natural","elementType":"geometry","stylers":[{"color":"#023e58"}]},
          {"featureType":"poi","elementType":"geometry","stylers":[{"color":"#283d6a"}]},
          {"featureType":"poi","elementType":"labels.text.fill","stylers":[{"color":"#6f9ba5"}]},
          {"featureType":"poi.park","elementType":"geometry.fill","stylers":[{"color":"#023e58"}]},
          {"featureType":"road","elementType":"geometry","stylers":[{"color":"#304a7d"}]},
          {"featureType":"road","elementType":"labels.text.fill","stylers":[{"color":"#98a5be"}]},
          {"featureType":"road.highway","elementType":"geometry","stylers":[{"color":"#2c6675"}]},
          {"featureType":"road.highway","elementType":"labels.text.fill","stylers":[{"color":"#b0d5ce"}]},
          {"featureType":"transit","elementType":"labels.text.fill","stylers":[{"color":"#98a5be"}]},
          {"featureType":"water","elementType":"geometry","stylers":[{"color":"#0e1626"}]},
          {"featureType":"water","elementType":"labels.text.fill","stylers":[{"color":"#4e6d70"}]}
        ]
    """.trimIndent()

    fun isDarkModeEnabled(context: Context): Boolean {
        return MetroDatabaseHelper.getInstance(context)
            .getPassengerPref(MetroDatabaseHelper.PREF_DARK_THEME, "false")
            .equals("true", ignoreCase = true)
    }

    fun shouldManageActivity(activity: Activity): Boolean {
        val pkg = activity::class.java.name
        if (pkg.startsWith("com.example.m1.admin.")) return false
        if (activity is SplashActivity) return false
        if (activity is NotificationsActivity) {
            val audience = activity.intent?.getStringExtra(NotificationsActivity.EXTRA_AUDIENCE)
            if (audience == "ADMIN") return false
        }
        return true
    }

    fun applyTheme(activity: Activity) {
        if (!shouldManageActivity(activity)) return
        val isDark = isDarkModeEnabled(activity)
        val root = activity.findViewById<View>(android.R.id.content) ?: return

        applyStatusBar(activity, isDark)
        traverseAndApply(root, isDark)
    }

    fun applyTheme(context: Context, root: View?) {
        root ?: return
        val isDark = isDarkModeEnabled(context)
        traverseAndApply(root, isDark)
    }

    fun applyMapStyle(context: Context, googleMap: GoogleMap?) {
        googleMap ?: return
        val isDark = isDarkModeEnabled(context)
        val style = if (isDark) MapStyleOptions(DARK_MAP_STYLE_JSON) else null
        googleMap.setMapStyle(style)
    }

    @Suppress("DEPRECATION")
    private fun applyStatusBar(activity: Activity, isDark: Boolean) {
        val window = activity.window
        window.statusBarColor = if (isDark) DARK_BG_MAIN else Color.parseColor("#F2F4F7")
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

    private fun isThemePillControl(view: View): Boolean {
        return view.id == R.id.fl_theme_sun ||
            view.id == R.id.fl_theme_moon ||
            view.id == R.id.iv_theme_sun ||
            view.id == R.id.iv_theme_moon
    }

    private fun traverseAndApply(view: View, isDark: Boolean) {
        if (isThemePillControl(view)) return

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
        } else if (view !is Button && view !is MaterialButton && view !is CircleImageView) {
            view.backgroundTintList = snap.bgTint
        }

        if (view is TextView && view !is Button && view !is MaterialButton) {
            snap.textColors?.let { view.setTextColor(it) }
        }
        if (view is EditText) {
            snap.hintTextColors?.let { view.setHintTextColor(it) }
        }
        if (view is ImageView && view !is CircleImageView) {
            view.imageTintList = snap.imageTint
        }
    }

    private fun applyDarkToView(view: View, snap: LightSnapshot) {
        // 1. CardView surfaces (keep QR code container white and solid brand cards colored)
        if (view is CardView) {
            val isQrContainer = view.findViewById<View>(R.id.iv_qr_code) != null
            val orig = snap.cardBgColor?.defaultColor
            if (!isQrContainer) {
                when {
                    view.id == R.id.bottom_nav -> view.setCardBackgroundColor(DARK_NAV_SURFACE)
                    orig in LIGHT_CARD_BGS -> view.setCardBackgroundColor(DARK_CARD_SURFACE)
                    orig in LIGHT_SUBSURFACE_BGS -> view.setCardBackgroundColor(DARK_INPUT_SURFACE)
                }
            }
        }

        // 2. Solid ColorDrawable backgrounds (root screens, nav bars, headers, dividers)
        if (snap.bgColor != null && view !is CardView && view !is Button && view !is MaterialButton) {
            when {
                snap.bgColor == Color.WHITE -> {
                    val isNavOrTopBar = view.id == R.id.bottom_user_nav ||
                        view.id == R.id.rl_settings_topbar
                    view.setBackgroundColor(if (isNavOrTopBar) DARK_NAV_SURFACE else DARK_CARD_SURFACE)
                }
                snap.bgColor in LIGHT_SCREEN_BGS -> view.setBackgroundColor(DARK_BG_MAIN)
                snap.bgColor in LIGHT_DIVIDER_BGS -> view.setBackgroundColor(DARK_DIVIDER)
            }
        }

        // 3. Drawable-backed inputs, circle icon buttons, pills, and settings cards
        if (snap.bgColor == null &&
            view !is CardView &&
            view !is Button &&
            view !is MaterialButton &&
            view !is SwitchCompat &&
            view !is CircleImageView
        ) {
            applyDarkDrawableTint(view)
        }

        // 4. TextView / EditText colors (keep white text on buttons/pills/banners intact)
        if (view is TextView && view !is Button && view !is MaterialButton) {
            val origColor = snap.textColors?.defaultColor
            when {
                origColor in LIGHT_PRIMARY_TEXT -> view.setTextColor(DARK_TEXT_PRIMARY)
                origColor in LIGHT_SECONDARY_TEXT -> view.setTextColor(DARK_TEXT_SECONDARY)
                origColor in LIGHT_BLUE_ACCENT -> view.setTextColor(DARK_BLUE_ACCENT)
                origColor in LIGHT_PURPLE_ACCENT -> view.setTextColor(DARK_PURPLE_ACCENT)
            }
        }

        if (view is EditText) {
            view.setTextColor(DARK_TEXT_PRIMARY)
            view.setHintTextColor(DARK_TEXT_SECONDARY)
        }

        // 5. ImageView icon tints
        if (view is ImageView && view !is CircleImageView && view.id != R.id.iv_qr_code) {
            val origTint = snap.imageTint?.defaultColor
            when {
                origTint in LIGHT_PRIMARY_TEXT -> view.imageTintList = ColorStateList.valueOf(DARK_TEXT_PRIMARY)
                origTint in LIGHT_SECONDARY_TEXT || origTint == Color.parseColor("#CBD5E1") ->
                    view.imageTintList = ColorStateList.valueOf(DARK_TEXT_SECONDARY)
                origTint in LIGHT_BLUE_ACCENT -> view.imageTintList = ColorStateList.valueOf(DARK_BLUE_ACCENT)
                origTint in LIGHT_PURPLE_ACCENT -> view.imageTintList = ColorStateList.valueOf(DARK_PURPLE_ACCENT)
            }
        }
    }

    private fun applyDarkDrawableTint(view: View) {
        when {
            view.id == R.id.btn_sign_out -> {
                view.backgroundTintList = ColorStateList.valueOf(DARK_SIGN_OUT_BG)
            }
            view.id == R.id.layout_theme_toggle -> {
                view.backgroundTintList = ColorStateList.valueOf(DARK_INPUT_SURFACE)
            }
            view.id == R.id.layout_nearby_sheet -> {
                view.backgroundTintList = ColorStateList.valueOf(DARK_CARD_SURFACE)
            }
            view.id == R.id.tab_active || view.id == R.id.tab_history -> {
                val tv = view as? TextView
                val isSelected = view.background != null && view.background !is ColorDrawable
                view.backgroundTintList = if (isSelected) ColorStateList.valueOf(DARK_TAB_ACTIVE) else null
                if (isSelected) tv?.setTextColor(DARK_BLUE_ACCENT)
            }
            view.id == R.id.chip_filter_all ||
                view.id == R.id.chip_filter_alerts ||
                view.id == R.id.chip_filter_offers ||
                view.id == R.id.chip_filter_tickets ||
                view.id == R.id.chip_map_all ||
                view.id == R.id.chip_map_blue ||
                view.id == R.id.chip_map_red ||
                view.id == R.id.chip_map_green -> {
                val isActiveWhiteText = (view as? TextView)?.currentTextColor == Color.WHITE
                view.backgroundTintList = if (isActiveWhiteText) null else ColorStateList.valueOf(DARK_INPUT_SURFACE)
            }
            view is EditText || view is Spinner -> {
                view.backgroundTintList = ColorStateList.valueOf(DARK_INPUT_SURFACE)
            }
            isWhiteIconOrInputBox(view) -> {
                view.backgroundTintList = ColorStateList.valueOf(DARK_INPUT_SURFACE)
            }
            isLightSurfaceCardDrawable(view) -> {
                view.backgroundTintList = ColorStateList.valueOf(DARK_CARD_SURFACE)
            }
        }
    }

    private fun isWhiteIconOrInputBox(view: View): Boolean {
        return when (view.id) {
            R.id.btn_settings_back,
            R.id.btn_settings_help,
            R.id.btn_edit_profile,
            R.id.iv_admin_panel,
            R.id.layout_notification_bell,
            R.id.btn_notifications_back,
            R.id.btn_daily_pass_back,
            R.id.btn_help_back,
            R.id.btn_saved_back,
            R.id.btn_saved_menu,
            R.id.btn_map_recenter,
            R.id.btn_map_my_location,
            R.id.btn_back,
            R.id.tv_country_code -> true
            else -> false
        }
    }

    private fun isLightSurfaceCardDrawable(view: View): Boolean {
        if (view !is ViewGroup) return false
        return view.findViewById<View>(R.id.tv_notif_title) != null ||
            view.findViewById<EditText>(R.id.et_phone_number) != null ||
            view.findViewById<EditText>(R.id.et_mobile) != null ||
            view.findViewById<EditText>(R.id.et_otp_1) != null
    }
}
