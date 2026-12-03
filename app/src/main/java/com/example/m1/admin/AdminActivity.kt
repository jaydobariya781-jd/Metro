package com.example.m1.admin

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import com.example.m1.AvatarStorageHelper
import com.example.m1.NotificationsActivity
import com.example.m1.R
import com.example.m1.TicketManager
import com.example.m1.db.MetroDatabaseHelper
import java.text.NumberFormat
import java.util.Locale

/**
 * Admin Panel Activity
 * Dedicated Admin Panel screen matching the requested System Overview design.
 */
class AdminActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!MetroDatabaseHelper.getInstance(this).isAdminLoggedIn()) {
            startActivity(Intent(this, AdminLoginActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_admin_panel)

        setupHeader()
        setupCards()
        setupTransactions()
        setupBottomNav()
    }

    override fun onResume() {
        super.onResume()
        AvatarStorageHelper.loadAdminAvatar(this, findViewById(R.id.iv_admin_profile))
        val db = MetroDatabaseHelper.getInstance(this)
        val numFmt = NumberFormat.getIntegerInstance(Locale("en", "IN"))

        findViewById<TextView>(R.id.tv_val_total_users)?.text =
            numFmt.format(db.getUsersCount())
        findViewById<TextView>(R.id.tv_val_daily_tickets)?.text =
            numFmt.format(db.getTicketsCountByStatus())
        findViewById<TextView>(R.id.tv_val_revenue)?.text =
            "₹${numFmt.format(db.getTotalRevenue().toInt())}"
        findViewById<TextView>(R.id.tv_val_total_stations)?.text =
            StationManager.getTotalCount().toString()
        findViewById<TextView>(R.id.tv_val_stations_status)?.text =
            "${StationManager.getActiveCount()} Active"

        loadRecentTransactionsFromDb()
        AdminThemeHelper.applyTheme(this)
    }

    private fun loadRecentTransactionsFromDb() {
        val container = findViewById<LinearLayout>(R.id.ll_admin_recent_transactions) ?: return
        findViewById<CardView>(R.id.card_trans_1)?.visibility = View.GONE
        findViewById<CardView>(R.id.card_trans_2)?.visibility = View.GONE

        container.removeAllViews()
        val recentTickets = TicketManager.getAllTickets(this).take(3)
        val inflater = LayoutInflater.from(this)

        for (ticket in recentTickets) {
            val card = inflater.inflate(R.layout.item_admin_ticket_card, container, false)
            card.findViewById<TextView>(R.id.tv_admin_tkt_title).text = ticket.ticketId
            card.findViewById<TextView>(R.id.tv_admin_tkt_subtitle).text =
                "${ticket.date} • ${ticket.time} • ${ticket.paymentMethod}"
            card.findViewById<TextView>(R.id.tv_admin_tkt_route).text =
                "${ticket.fromStation} → ${ticket.toStation}"
            card.findViewById<TextView>(R.id.tv_admin_tkt_fare).text =
                "₹${"%.2f".format(ticket.fare)}"

            val tvStatus = card.findViewById<TextView>(R.id.tv_admin_tkt_status)
            tvStatus.text = ticket.status.uppercase()
            when (ticket.status.uppercase()) {
                "EXPIRED" -> {
                    tvStatus.background = ContextCompat.getDrawable(this, R.drawable.bg_badge_grey)
                    tvStatus.setTextColor(Color.parseColor("#64748B"))
                }
                "PAID" -> {
                    tvStatus.background = ContextCompat.getDrawable(this, R.drawable.bg_badge_pending)
                    tvStatus.setTextColor(Color.parseColor("#C2410C"))
                }
                else -> {
                    tvStatus.background = ContextCompat.getDrawable(this, R.drawable.bg_badge_completed)
                    tvStatus.setTextColor(Color.parseColor("#16A34A"))
                }
            }

            card.setOnClickListener {
                Toast.makeText(
                    this,
                    "#${ticket.ticketId}: ${ticket.fromStation} → ${ticket.toStation} • ₹${"%.2f".format(ticket.fare)} (${ticket.status})",
                    Toast.LENGTH_SHORT
                ).show()
            }
            container.addView(card)
        }
    }

    private fun setupHeader() {
        // Notification bell click -> open Admin Alerts
        findViewById<ImageView>(R.id.iv_admin_bell)?.setOnClickListener {
            val intent = Intent(this, NotificationsActivity::class.java).apply {
                putExtra(NotificationsActivity.EXTRA_AUDIENCE, "ADMIN")
            }
            startActivity(intent)
        }

        // Admin profile avatar click
        findViewById<ImageView>(R.id.iv_admin_profile)?.setOnClickListener {
            Toast.makeText(this, "Logged in as Metro Administrator", Toast.LENGTH_SHORT).show()
        }

        // Tap Admin logo/title to exit back to passenger app
        findViewById<TextView>(R.id.tv_admin_brand)?.setOnClickListener {
            finish()
        }
    }

    private fun setupCards() {
        findViewById<CardView>(R.id.card_total_users)?.setOnClickListener {
            startActivity(Intent(this, AdminUsersActivity::class.java))
        }

        findViewById<CardView>(R.id.card_daily_tickets)?.setOnClickListener {
            startActivity(Intent(this, AdminDailyTicketsActivity::class.java))
        }

        findViewById<CardView>(R.id.card_revenue)?.setOnClickListener {
            startActivity(Intent(this, AdminRevenueActivity::class.java))
        }

        findViewById<CardView>(R.id.card_manage_stations)?.setOnClickListener {
            startActivity(Intent(this, AdminManageStationsActivity::class.java))
        }
    }

    private fun setupTransactions() {
        findViewById<TextView>(R.id.tv_admin_view_all)?.setOnClickListener {
            startActivity(Intent(this, AdminRevenueActivity::class.java))
        }

        findViewById<CardView>(R.id.card_trans_1)?.setOnClickListener {
            Toast.makeText(this, "Transaction #AMD20260901: Aarav Patel • ₹25.00 (COMPLETED)", Toast.LENGTH_SHORT).show()
        }

        findViewById<CardView>(R.id.card_trans_2)?.setOnClickListener {
            Toast.makeText(this, "Transaction #AMD20260902: Kabir Mehta • ₹15.00 (PENDING)", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupBottomNav() {
        findViewById<LinearLayout>(R.id.nav_admin_home)?.setOnClickListener {
            // Already on home dashboard
        }

        findViewById<LinearLayout>(R.id.nav_admin_users)?.setOnClickListener {
            startActivity(Intent(this, AdminUsersActivity::class.java))
        }

        findViewById<LinearLayout>(R.id.nav_admin_settings)?.setOnClickListener {
            startActivity(Intent(this, AdminSettingsActivity::class.java))
        }
    }
}
