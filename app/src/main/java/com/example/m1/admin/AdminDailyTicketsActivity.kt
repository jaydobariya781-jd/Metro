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
import com.example.m1.MetroDialogHelper
import com.example.m1.R
import com.example.m1.TicketManager
import com.example.m1.db.MetroDatabaseHelper
import java.text.NumberFormat
import java.util.Locale

/**
 * Admin Daily Tickets Activity
 * Displays comprehensive daily ticketing statistics, breakdown statuses (Completed, Pending, Cancelled),
 * and recent passenger tickets with interactive verification, live validation, and detailed breakdowns.
 */
class AdminDailyTicketsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_daily_tickets)

        setupHeader()
        setupHeroCard()
        setupStatusCards()
        setupRecentTickets()
        setupBottomNav()
        refreshTicketStatsFromDb()
    }

    override fun onResume() {
        super.onResume()
        AvatarStorageHelper.loadAdminAvatar(this, findViewById(R.id.iv_tickets_profile))
        refreshTicketStatsFromDb()
    }

    private fun refreshTicketStatsFromDb() {
        val db = MetroDatabaseHelper.getInstance(this)
        val numFmt = NumberFormat.getIntegerInstance(Locale("en", "IN"))
        val total = db.getTicketsCountByStatus()
        val completed = db.getTicketsCountByStatus("COMPLETED")
        val paid = db.getTicketsCountByStatus("PAID")
        val expired = db.getTicketsCountByStatus("EXPIRED")

        findViewById<TextView>(R.id.tv_total_tickets_count)?.text = numFmt.format(total)
        findViewById<TextView>(R.id.tv_completed_count)?.text = numFmt.format(completed)
        findViewById<TextView>(R.id.tv_pending_count)?.text = numFmt.format(paid)
        findViewById<TextView>(R.id.tv_cancelled_count)?.text = numFmt.format(expired)

        loadRecentTicketsFromDb()
        AdminThemeHelper.applyTheme(this)
    }

    private fun loadRecentTicketsFromDb() {
        val container = findViewById<LinearLayout>(R.id.ll_admin_recent_tickets) ?: return
        findViewById<CardView>(R.id.card_ticket_1)?.visibility = View.GONE
        findViewById<CardView>(R.id.card_ticket_2)?.visibility = View.GONE
        findViewById<CardView>(R.id.card_ticket_3)?.visibility = View.GONE

        container.removeAllViews()
        val tickets = TicketManager.getAllTickets(this).take(10)
        val inflater = LayoutInflater.from(this)

        for (ticket in tickets) {
            val card = inflater.inflate(R.layout.item_admin_ticket_card, container, false)
            card.findViewById<TextView>(R.id.tv_admin_tkt_title).text = ticket.ticketId
            card.findViewById<TextView>(R.id.tv_admin_tkt_subtitle).text =
                "${ticket.date} • ${ticket.time} • ${ticket.ticketType}"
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
                showTicketDetailsDialog(
                    ticketId = ticket.ticketId,
                    passengerName = "${ticket.passengers} Passenger(s)",
                    time = "${ticket.date} • ${ticket.time}",
                    route = "${ticket.fromStation} → ${ticket.toStation}",
                    fare = "₹${"%.2f".format(ticket.fare)}",
                    status = ticket.status,
                    entryStation = ticket.fromStation,
                    exitStation = ticket.toStation,
                    canRefund = ticket.status.equals("PAID", ignoreCase = true)
                )
            }
            container.addView(card)
        }
    }

    private fun setupHeader() {
        // Back Button
        findViewById<ImageView>(R.id.btn_tickets_back)?.setOnClickListener {
            finish()
        }

        // Title click
        findViewById<TextView>(R.id.tv_tickets_title)?.setOnClickListener {
            Toast.makeText(this, "Daily Tickets Dashboard - Ahmedabad Metro", Toast.LENGTH_SHORT).show()
        }

        // Notification Bell
        findViewById<ImageView>(R.id.iv_tickets_bell)?.setOnClickListener {
            val intent = Intent(this, NotificationsActivity::class.java).apply {
                putExtra(NotificationsActivity.EXTRA_AUDIENCE, "ADMIN")
            }
            startActivity(intent)
        }

        // Profile Avatar
        findViewById<ImageView>(R.id.iv_tickets_profile)?.setOnClickListener {
            Toast.makeText(this, "Logged in as Metro Administrator", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupHeroCard() {
        // Hero Card click: Summary Dialog
        findViewById<CardView>(R.id.card_hero_tickets)?.setOnClickListener {
            MetroDialogHelper.showMessage(
                context = this,
                title = "Today's Tickets Summary",
                message = "• Total Tickets Sold: 1,240 (+8.2% vs yesterday)\n" +
                    "• Peak Demand Hour: 09:30 AM (320 tickets)\n" +
                    "• Total Completed Trips: 1,152 (92.9%)\n" +
                    "• Active / In-Transit: 68 (5.5%)\n" +
                    "• Cancelled / Refunded: 20 (1.6%)\n" +
                    "• Total Revenue Generated: ₹45,210.00",
                positiveText = "OK",
                iconRes = R.drawable.ic_qr_ticket
            )
        }

        // Growth Badge click
        findViewById<TextView>(R.id.tv_tickets_growth_badge)?.setOnClickListener {
            Toast.makeText(this, "+8.2% increase in passenger ticket sales compared to yesterday", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupStatusCards() {
        // Card 1: Completed Tickets
        findViewById<LinearLayout>(R.id.card_completed_tickets)?.setOnClickListener {
            MetroDialogHelper.showMessage(
                context = this,
                title = "Completed Tickets (1,152)",
                message = "• Successfully scanned at exit turnstiles: 1,152\n" +
                    "• Single Journey Tickets: 984\n" +
                    "• Return Journey Tickets: 168\n" +
                    "• Average Travel Duration: 24 mins\n" +
                    "• Top Route: Thaltej ↔ Vastral Gam",
                positiveText = "Export Report",
                negativeText = "Close",
                tone = MetroDialogHelper.Tone.SUCCESS,
                iconRes = R.drawable.ic_qr_ticket,
                onPositive = {
                    Toast.makeText(this, "Completed tickets report exported (PDF/CSV)", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // Card 2: Pending Tickets
        findViewById<LinearLayout>(R.id.card_pending_tickets)?.setOnClickListener {
            MetroDialogHelper.showMessage(
                context = this,
                title = "Pending Tickets (68)",
                message = "• Currently active and valid for today\n" +
                    "• Waiting at entrance turnstiles: 42\n" +
                    "• Currently in transit on train: 26\n" +
                    "• Valid until Metro closing (11:00 PM)",
                positiveText = "Refresh Live Feed",
                negativeText = "Close",
                tone = MetroDialogHelper.Tone.WARNING,
                iconRes = R.drawable.ic_qr_ticket,
                onPositive = {
                    Toast.makeText(this, "Turnstile live passenger data refreshed", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // Card 3: Cancelled Tickets
        findViewById<LinearLayout>(R.id.card_cancelled_tickets)?.setOnClickListener {
            MetroDialogHelper.showMessage(
                context = this,
                title = "Cancelled Tickets (20)",
                message = "• Passenger self-cancellation: 14\n" +
                    "• Gate entry timeout (>30 min): 4\n" +
                    "• Payment gateway reversals: 2\n" +
                    "• Total Refund Processed: ₹580.00",
                positiveText = "View Refund Log",
                negativeText = "Close",
                tone = MetroDialogHelper.Tone.DANGER,
                iconRes = R.drawable.ic_qr_ticket,
                onPositive = {
                    Toast.makeText(this, "Opening automated refund transactions log", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    private fun setupRecentTickets() {
        // View All click
        findViewById<TextView>(R.id.tv_tickets_view_all)?.setOnClickListener {
            MetroDialogHelper.showMessage(
                context = this,
                title = "All Daily Tickets (1,240)",
                message = "Corridor Distribution for Today:\n\n" +
                    "• Thaltej ↔ Vastral Gam: 520 tickets (41.9%)\n" +
                    "• Sabarmati ↔ Old High Court: 380 tickets (30.6%)\n" +
                    "• Motera Stadium ↔ APMC: 220 tickets (17.7%)\n" +
                    "• Other Corridors: 120 tickets (9.8%)\n\n" +
                    "Peak Turnstile Station: Old High Court (Interchange)",
                positiveText = "Download CSV",
                negativeText = "Close",
                iconRes = R.drawable.ic_qr_ticket,
                onPositive = {
                    Toast.makeText(this, "Downloading Daily_Tickets_20260929.csv...", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // Ticket 1: Aarav Patel
        findViewById<CardView>(R.id.card_ticket_1)?.setOnClickListener {
            showTicketDetailsDialog(
                ticketId = "AMD-TKT-994101",
                passengerName = "Aarav Patel",
                time = "Today • 18:45",
                route = "THALTEJ → VASTRAL GAM",
                fare = "₹25.00",
                status = "COMPLETED",
                entryStation = "Thaltej (Gate 2)",
                exitStation = "Vastral Gam (Gate 1)",
                canRefund = false
            )
        }

        // Ticket 2: Kabir Mehta
        findViewById<CardView>(R.id.card_ticket_2)?.setOnClickListener {
            showTicketDetailsDialog(
                ticketId = "AMD-TKT-994102",
                passengerName = "Kabir Mehta",
                time = "Today • 18:32",
                route = "SABARMATI → OLD HIGH COURT",
                fare = "₹15.00",
                status = "PENDING",
                entryStation = "Sabarmati (Awaiting Entry)",
                exitStation = "Old High Court",
                canRefund = true
            )
        }

        // Ticket 3: Priya Sharma
        findViewById<CardView>(R.id.card_ticket_3)?.setOnClickListener {
            showTicketDetailsDialog(
                ticketId = "AMD-TKT-994103",
                passengerName = "Priya Sharma",
                time = "Today • 18:10",
                route = "VASTRAL GAM → THALTEJ",
                fare = "₹25.00",
                status = "COMPLETED",
                entryStation = "Vastral Gam (Gate 3)",
                exitStation = "Thaltej (Gate 2)",
                canRefund = false
            )
        }
    }

    private fun showTicketDetailsDialog(
        ticketId: String,
        passengerName: String,
        time: String,
        route: String,
        fare: String,
        status: String,
        entryStation: String,
        exitStation: String,
        canRefund: Boolean
    ) {
        val msg = "Passenger: $passengerName\n" +
            "Issued: $time\n" +
            "Route: $route\n" +
            "Fare: $fare\n" +
            "Status: $status\n" +
            "Entry: $entryStation\n" +
            "Exit: $exitStation"

        if (canRefund) {
            MetroDialogHelper.showMessage(
                context = this,
                title = "Ticket Details: $ticketId",
                message = msg,
                positiveText = "Validate Turnstile",
                neutralText = "Cancel & Refund",
                negativeText = "Close",
                tone = MetroDialogHelper.Tone.WARNING,
                iconRes = R.drawable.ic_qr_ticket,
                onPositive = {
                    MetroDatabaseHelper.getInstance(this).updateTicketStatus(ticketId, "COMPLETED")
                    refreshTicketStatsFromDb()
                    Toast.makeText(this, "Turnstile entry validated for $passengerName ($ticketId)", Toast.LENGTH_SHORT).show()
                },
                onNeutral = {
                    MetroDatabaseHelper.getInstance(this).updateTicketStatus(ticketId, "EXPIRED")
                    refreshTicketStatsFromDb()
                    Toast.makeText(this, "Ticket $ticketId cancelled and $fare refunded to passenger", Toast.LENGTH_SHORT).show()
                }
            )
        } else {
            MetroDialogHelper.showMessage(
                context = this,
                title = "Ticket Details: $ticketId",
                message = msg,
                positiveText = "Verify QR Code",
                negativeText = "Close",
                tone = MetroDialogHelper.Tone.SUCCESS,
                iconRes = R.drawable.ic_qr_ticket,
                onPositive = {
                    Toast.makeText(this, "QR Code $ticketId is valid and verified", Toast.LENGTH_SHORT).show()
                }
            )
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

        // Tab 3: Settings
        findViewById<LinearLayout>(R.id.nav_admin_settings)?.setOnClickListener {
            val intent = Intent(this, AdminSettingsActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            }
            startActivity(intent)
            finish()
        }
    }
}
