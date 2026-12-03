package com.example.m1

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.m1.admin.AdminDailyTicketsActivity
import com.example.m1.admin.AdminManageStationsActivity
import com.example.m1.db.MetroDatabaseHelper
import com.example.m1.db.NotificationModel
import com.google.android.material.button.MaterialButton

/**
 * Live Notifications Activity backed by SQLite (MetroDatabaseHelper).
 * Supports both Passenger Notifications and Admin Alerts (with Broadcast Alert support).
 */
class NotificationsActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_AUDIENCE = "extra_audience" // "PASSENGER" or "ADMIN"
    }

    private lateinit var llContainer: LinearLayout
    private lateinit var chipAll: TextView
    private lateinit var chipAlerts: TextView
    private lateinit var chipOffers: TextView
    private lateinit var chipTickets: TextView
    private lateinit var btnBroadcast: MaterialButton

    private var audience = "PASSENGER"
    private var currentCategory = "ALL"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications)

        audience = intent.getStringExtra(EXTRA_AUDIENCE) ?: "PASSENGER"

        initViews()
        setupAudienceMode()
        setupHeader()
        setupFilters()
        setupBroadcastButton()
        setupBottomNav()
        loadNotifications()
    }

    override fun onResume() {
        super.onResume()
        loadNotifications()
    }

    private fun initViews() {
        llContainer = findViewById(R.id.ll_notifications_container)
        chipAll = findViewById(R.id.chip_filter_all)
        chipAlerts = findViewById(R.id.chip_filter_alerts)
        chipOffers = findViewById(R.id.chip_filter_offers)
        chipTickets = findViewById(R.id.chip_filter_tickets)
        btnBroadcast = findViewById(R.id.btn_broadcast_alert)
    }

    private fun setupAudienceMode() {
        if (audience == "ADMIN") {
            findViewById<TextView>(R.id.tv_notifications_title)?.text = "Admin Alerts"
            findViewById<View>(R.id.bottom_user_nav)?.visibility = View.GONE
            btnBroadcast.visibility = View.VISIBLE
            chipOffers.text = "Admin Feed"
        } else {
            findViewById<TextView>(R.id.tv_notifications_title)?.text = "Notifications"
            btnBroadcast.visibility = View.GONE
        }
    }

    private fun setupHeader() {
        findViewById<ImageView>(R.id.btn_notifications_back)?.setOnClickListener {
            finish()
        }

        findViewById<TextView>(R.id.tv_mark_all_read)?.setOnClickListener {
            MetroDatabaseHelper.getInstance(this).markAllNotificationsRead(audience)
            loadNotifications()
            Toast.makeText(this, "All notifications marked as read ✓", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupFilters() {
        val chipMap = listOf(
            chipAll to "ALL",
            chipAlerts to "ALERT",
            chipOffers to (if (audience == "ADMIN") "ADMIN" else "OFFER"),
            chipTickets to "TICKET"
        )

        for ((chip, category) in chipMap) {
            chip.setOnClickListener {
                currentCategory = category
                chipMap.forEach { (c, _) ->
                    if (c == chip) {
                        c.background = ContextCompat.getDrawable(this, R.drawable.bg_filter_pill_active)
                        c.setTextColor(Color.WHITE)
                    } else {
                        c.background = ContextCompat.getDrawable(this, R.drawable.bg_filter_pill_inactive)
                        c.setTextColor(Color.parseColor("#64748B"))
                    }
                }
                loadNotifications()
            }
        }
    }

    private fun setupBroadcastButton() {
        btnBroadcast.setOnClickListener {
            val layout = MetroDialogHelper.createFormContainer(this)
            val etTitle = MetroDialogHelper.createInput(
                this,
                "Alert Title (e.g. Blue Line Express Service)"
            )
            val etMessage = MetroDialogHelper.createInput(
                this,
                "Message for all metro passengers...",
                minLines = 3,
                singleLine = false
            )
            layout.addView(MetroDialogHelper.createLabel(this, "Alert Title", topMarginDp = 2))
            layout.addView(etTitle)
            layout.addView(MetroDialogHelper.createLabel(this, "Broadcast Message", topMarginDp = 4))
            layout.addView(etMessage)

            MetroDialogHelper.showCustomForm(
                context = this,
                title = "Broadcast Metro Alert",
                contentView = layout,
                positiveText = "Send Alert",
                negativeText = "Cancel",
                iconRes = R.drawable.ic_bell,
                onValidatePositive = { dialog ->
                    val title = etTitle.text.toString().trim()
                    val msg = etMessage.text.toString().trim()
                    if (title.length < 3) {
                        etTitle.error = "Enter alert title (min 3 characters)"
                        etTitle.requestFocus()
                        return@showCustomForm
                    }
                    if (msg.length < 5) {
                        etMessage.error = "Enter broadcast message (min 5 characters)"
                        etMessage.requestFocus()
                        return@showCustomForm
                    }
                    MetroDatabaseHelper.getInstance(this).addNotification(
                        title = title,
                        subtitle = "OFFICIAL METRO ADVISORY",
                        message = msg,
                        category = "ALERT",
                        audience = "ALL",
                        actionTarget = "MAP"
                    )
                    loadNotifications()
                    Toast.makeText(this, "Alert broadcast to all passengers!", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                }
            )
        }
    }

    private fun loadNotifications() {
        val db = MetroDatabaseHelper.getInstance(this)
        val items = db.getNotifications(audience = audience, categoryFilter = currentCategory)
        val inflater = LayoutInflater.from(this)

        llContainer.removeAllViews()

        if (items.isEmpty()) {
            val emptyTv = TextView(this).apply {
                text = "No notifications right now 🎉"
                textSize = 15f
                setTextColor(Color.parseColor("#94A3B8"))
                setPadding(0, 80, 0, 80)
                gravity = Gravity.CENTER
            }
            llContainer.addView(emptyTv)
            if (audience == "ADMIN") {
                com.example.m1.admin.AdminThemeHelper.applyTheme(this)
            } else {
                UserThemeHelper.applyTheme(this)
                UserLanguageHelper.applyLanguage(this)
            }
            return
        }

        for (item in items) {
            val card = inflater.inflate(R.layout.item_notification_card, llContainer, false)
            val iconBox = card.findViewById<LinearLayout>(R.id.ll_notif_icon_box)
            val ivIcon = card.findViewById<ImageView>(R.id.iv_notif_icon)
            val tvTitle = card.findViewById<TextView>(R.id.tv_notif_title)
            val tvSub = card.findViewById<TextView>(R.id.tv_notif_subtitle)
            val tvTime = card.findViewById<TextView>(R.id.tv_notif_time)
            val dotUnread = card.findViewById<View>(R.id.view_notif_unread_dot)
            val tvBody = card.findViewById<TextView>(R.id.tv_notif_body)
            val btnAction = card.findViewById<TextView>(R.id.btn_notif_action)
            val btnDelete = card.findViewById<TextView>(R.id.btn_notif_delete)

            tvTitle.text = item.title
            tvSub.text = item.subtitle
            tvTime.text = item.timeLabel
            tvBody.text = item.message
            dotUnread.visibility = if (item.isRead) View.GONE else View.VISIBLE

            styleNotificationCard(item, iconBox, ivIcon, tvSub, btnAction)

            val handleOpen = {
                if (!item.isRead) {
                    db.markNotificationRead(item.id)
                    dotUnread.visibility = View.GONE
                }
                handleNotificationAction(item)
            }

            card.setOnClickListener { handleOpen() }
            btnAction.setOnClickListener { handleOpen() }
            btnDelete.setOnClickListener {
                db.deleteNotification(item.id)
                loadNotifications()
                Toast.makeText(this, "Notification dismissed", Toast.LENGTH_SHORT).show()
            }

            llContainer.addView(card)
        }

        // Add Clear All footer button
        val clearBtn = TextView(this).apply {
            text = "Clear All Notifications"
            textSize = 13f
            setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER
            setPadding(20, 24, 20, 32)
            setOnClickListener {
                MetroDialogHelper.showMessage(
                    context = this@NotificationsActivity,
                    title = "Clear All Notifications",
                    message = "Do you want to clear all current notifications?",
                    positiveText = "Clear All",
                    negativeText = "Cancel",
                    tone = MetroDialogHelper.Tone.DANGER,
                    iconRes = R.drawable.ic_trash_delete,
                    onPositive = {
                        db.clearNotifications(audience)
                        loadNotifications()
                        Toast.makeText(this@NotificationsActivity, "Notifications cleared", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
        llContainer.addView(clearBtn)
        if (audience == "ADMIN") {
            com.example.m1.admin.AdminThemeHelper.applyTheme(this)
        } else {
            UserThemeHelper.applyTheme(this)
            UserLanguageHelper.applyLanguage(this)
        }
    }

    private fun styleNotificationCard(
        item: NotificationModel,
        iconBox: LinearLayout,
        ivIcon: ImageView,
        tvSub: TextView,
        btnAction: TextView
    ) {
        when (item.category.uppercase()) {
            "TICKET" -> {
                iconBox.background = ContextCompat.getDrawable(this, R.drawable.bg_icon_box_green)
                ivIcon.setImageResource(R.drawable.ic_ticket_voucher)
                ivIcon.setColorFilter(Color.parseColor("#16A34A"))
                tvSub.setTextColor(Color.parseColor("#16A34A"))
            }
            "OFFER" -> {
                iconBox.background = ContextCompat.getDrawable(this, R.drawable.bg_icon_box_amber)
                ivIcon.setImageResource(R.drawable.ic_ticket_voucher)
                ivIcon.setColorFilter(Color.parseColor("#D97706"))
                tvSub.setTextColor(Color.parseColor("#D97706"))
            }
            "ADMIN" -> {
                iconBox.background = ContextCompat.getDrawable(this, R.drawable.bg_icon_box_purple)
                ivIcon.setImageResource(R.drawable.ic_admin_shield)
                ivIcon.setColorFilter(Color.parseColor("#7C3AED"))
                tvSub.setTextColor(Color.parseColor("#7C3AED"))
            }
            else -> {
                iconBox.background = ContextCompat.getDrawable(this, R.drawable.bg_icon_box_blue)
                ivIcon.setImageResource(R.drawable.ic_train)
                ivIcon.setColorFilter(Color.parseColor("#0057B7"))
                tvSub.setTextColor(Color.parseColor("#0057B7"))
            }
        }

        val actionLabel = when {
            item.actionTarget.startsWith("TICKET:") -> "View QR Ticket →"
            item.actionTarget == "DAILY_PASS" -> "Get Daily Pass →"
            item.actionTarget == "MAP" -> "View Metro Map →"
            item.actionTarget == "ADMIN_STATIONS" -> "Manage Stations →"
            item.actionTarget == "ADMIN_TICKETS" -> "View Daily Tickets →"
            else -> ""
        }

        if (actionLabel.isNotEmpty()) {
            btnAction.text = actionLabel
            btnAction.visibility = View.VISIBLE
        } else {
            btnAction.visibility = View.GONE
        }
    }

    private fun handleNotificationAction(item: NotificationModel) {
        when {
            item.actionTarget.startsWith("TICKET:") -> {
                val ticketId = item.actionTarget.removePrefix("TICKET:")
                val intent = Intent(this, BookingSuccessActivity::class.java).apply {
                    putExtra("TICKET_ID", ticketId)
                }
                startActivity(intent)
            }
            item.actionTarget == "DAILY_PASS" -> {
                startActivity(Intent(this, DailyPassOtpActivity::class.java))
            }
            item.actionTarget == "MAP" -> {
                startActivity(Intent(this, MapActivity::class.java))
            }
            item.actionTarget == "ADMIN_STATIONS" -> {
                startActivity(Intent(this, AdminManageStationsActivity::class.java))
            }
            item.actionTarget == "ADMIN_TICKETS" -> {
                startActivity(Intent(this, AdminDailyTicketsActivity::class.java))
            }
            else -> {
                MetroDialogHelper.showMessage(
                    context = this,
                    title = item.title,
                    message = item.message,
                    positiveText = "OK",
                    iconRes = R.drawable.ic_bell
                )
            }
        }
    }

    private fun setupBottomNav() {
        findViewById<LinearLayout>(R.id.nav_notif_home)?.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            startActivity(intent)
            finish()
        }

        findViewById<LinearLayout>(R.id.nav_notif_tickets)?.setOnClickListener {
            startActivity(Intent(this, MyTicketsActivity::class.java))
            finish()
        }

        findViewById<LinearLayout>(R.id.nav_notif_map)?.setOnClickListener {
            startActivity(Intent(this, MapActivity::class.java))
            finish()
        }

        findViewById<LinearLayout>(R.id.nav_notif_profile)?.setOnClickListener {
            val intent = Intent(this, ProfileActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            }
            startActivity(intent)
            finish()
        }
    }
}
