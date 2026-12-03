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
import androidx.appcompat.app.AlertDialog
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
 * Admin Revenue Details Activity
 * Displays comprehensive revenue metrics, breakdowns (UPI, Cash, Card), and detailed transactions.
 */
class AdminRevenueActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_revenue)

        setupHeader()
        setupHeroCard()
        setupBreakdownCards()
        setupTransactions()
        setupBottomNav()
        refreshRevenueFromDb()
    }

    override fun onResume() {
        super.onResume()
        AvatarStorageHelper.loadAdminAvatar(this, findViewById(R.id.iv_revenue_profile))
        refreshRevenueFromDb()
    }

    private fun refreshRevenueFromDb() {
        val db = MetroDatabaseHelper.getInstance(this)
        val numFmt = NumberFormat.getIntegerInstance(Locale("en", "IN"))
        val totalRev = db.getTotalRevenue()
        val upiRev = db.getRevenueByPaymentMethod("UPI")
        val cashRev = db.getRevenueByPaymentMethod("Cash")
        val cardRev = db.getRevenueByPaymentMethod("Card") + db.getRevenueByPaymentMethod("Net Banking")

        findViewById<TextView>(R.id.tv_today_revenue_amount)?.text = "₹${numFmt.format(totalRev.toInt())}"
        findViewById<TextView>(R.id.tv_rev_upi_amount)?.text = formatCompactRupees(upiRev)
        findViewById<TextView>(R.id.tv_rev_cash_amount)?.text = formatCompactRupees(cashRev)
        findViewById<TextView>(R.id.tv_rev_card_amount)?.text = formatCompactRupees(cardRev)

        loadRevenueTransactionsFromDb()
        AdminThemeHelper.applyTheme(this)
    }

    private fun loadRevenueTransactionsFromDb() {
        val container = findViewById<LinearLayout>(R.id.ll_admin_revenue_transactions) ?: return
        findViewById<CardView>(R.id.card_rev_trans_1)?.visibility = View.GONE
        findViewById<CardView>(R.id.card_rev_trans_2)?.visibility = View.GONE
        findViewById<CardView>(R.id.card_rev_trans_3)?.visibility = View.GONE
        findViewById<CardView>(R.id.card_rev_trans_4)?.visibility = View.GONE

        container.removeAllViews()
        val tickets = TicketManager.getAllTickets(this).take(10)
        val inflater = LayoutInflater.from(this)

        for (ticket in tickets) {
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
                showTransactionDialog(
                    txnId = ticket.ticketId,
                    name = "${ticket.passengers} Passenger(s)",
                    time = "${ticket.date} • ${ticket.time}",
                    route = "${ticket.fromStation} → ${ticket.toStation}",
                    fare = "₹${"%.2f".format(ticket.fare)}",
                    method = ticket.paymentMethod,
                    status = ticket.status
                )
            }
            container.addView(card)
        }
    }

    private fun formatCompactRupees(amount: Double): String {
        return if (amount >= 1000.0) {
            "₹${"%.1f".format(amount / 1000.0)}k"
        } else {
            "₹${amount.toInt()}"
        }
    }

    private fun setupHeader() {
        // Circular Back Button Click
        findViewById<ImageView>(R.id.btn_revenue_back)?.setOnClickListener {
            finish()
        }

        // Bell Notification Click
        findViewById<ImageView>(R.id.iv_revenue_bell)?.setOnClickListener {
            val intent = Intent(this, NotificationsActivity::class.java).apply {
                putExtra(NotificationsActivity.EXTRA_AUDIENCE, "ADMIN")
            }
            startActivity(intent)
        }

        // Profile Avatar Click
        findViewById<ImageView>(R.id.iv_revenue_profile)?.setOnClickListener {
            Toast.makeText(this, "Admin Session: Financial Operations Manager", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupHeroCard() {
        findViewById<CardView>(R.id.card_hero_revenue)?.setOnClickListener {
            MetroDialogHelper.showMessage(
                context = this,
                title = "Today's Revenue Summary",
                message = "Total Collected: ₹45,210.00\nTickets Issued: 1,240\nYesterday's Total: ₹46,321.00 (-2.4%)\nAverage Fare: ₹36.45 per ticket",
                positiveText = "OK",
                tone = MetroDialogHelper.Tone.SUCCESS,
                iconRes = R.drawable.ic_rupee_icon
            )
        }
    }

    private fun setupBreakdownCards() {
        // Card 1: UPI
        findViewById<LinearLayout>(R.id.card_breakdown_upi)?.setOnClickListener {
            MetroDialogHelper.showMessage(
                context = this,
                title = "UPI Collections (₹28.4k)",
                message = "Share: 62.8% of daily revenue\n• Google Pay: ₹12,496 (44%)\n• PhonePe: ₹10,792 (38%)\n• Paytm / Other UPI: ₹5,112 (18%)\nTotal UPI Transactions: 778",
                positiveText = "Close",
                iconRes = R.drawable.ic_rupee_icon
            )
        }

        // Card 2: Cash
        findViewById<LinearLayout>(R.id.card_breakdown_cash)?.setOnClickListener {
            MetroDialogHelper.showMessage(
                context = this,
                title = "Cash Collections (₹12.1k)",
                message = "Share: 26.7% of daily revenue\n• Station Counter 1: ₹6,800\n• Station Counter 2: ₹5,300\nTotal Cash Tickets: 332",
                positiveText = "Close",
                iconRes = R.drawable.ic_rupee_icon
            )
        }

        // Card 3: Card
        findViewById<LinearLayout>(R.id.card_breakdown_card)?.setOnClickListener {
            MetroDialogHelper.showMessage(
                context = this,
                title = "Metro Smart Card (₹4.7k)",
                message = "Share: 10.5% of daily revenue\n• Ahmedabad Metro Smart Card Recharges: ₹3,500\n• RuPay Transit Cards: ₹1,200\nTotal Card Transactions: 130",
                positiveText = "Close",
                iconRes = R.drawable.ic_rupee_icon
            )
        }
    }

    private fun setupTransactions() {
        // View All click
        findViewById<TextView>(R.id.tv_revenue_view_all)?.setOnClickListener {
            Toast.makeText(this, "Showing all 1,240 transactions for today", Toast.LENGTH_SHORT).show()
        }

        // Transaction 1: Aarav Patel
        findViewById<CardView>(R.id.card_rev_trans_1)?.setOnClickListener {
            showTransactionDialog(
                txnId = "AMD-TXN-20260901",
                name = "Aarav Patel",
                time = "Today • 18:45",
                route = "Thaltej → vastral Gam",
                fare = "₹25.00",
                method = "UPI (Google Pay)",
                status = "Completed"
            )
        }

        // Transaction 2: Kabir Mehta
        findViewById<CardView>(R.id.card_rev_trans_2)?.setOnClickListener {
            showTransactionDialog(
                txnId = "AMD-TXN-20260902",
                name = "Kabir Mehta",
                time = "Today • 18:32",
                route = "Sabarmati → Old High Court",
                fare = "₹15.00",
                method = "UPI (Pending Gateway Response)",
                status = "Pending"
            )
        }

        // Transaction 3: Priya Sharma
        findViewById<CardView>(R.id.card_rev_trans_3)?.setOnClickListener {
            showTransactionDialog(
                txnId = "AMD-TXN-20260903",
                name = "Priya Sharma",
                time = "Today • 18:15",
                route = "Motera Stadium → Paldi (2 Tickets)",
                fare = "₹40.00",
                method = "Credit/Debit Card",
                status = "Completed"
            )
        }

        // Transaction 4: Raj Sharma
        findViewById<CardView>(R.id.card_rev_trans_4)?.setOnClickListener {
            showTransactionDialog(
                txnId = "AMD-TXN-20260904",
                name = "Raj Sharma",
                time = "Today • 17:50",
                route = "Thaltej → Vastral Gam",
                fare = "₹25.00",
                method = "Cash (Counter 1)",
                status = "Completed"
            )
        }
    }

    private fun showTransactionDialog(
        txnId: String,
        name: String,
        time: String,
        route: String,
        fare: String,
        method: String,
        status: String
    ) {
        MetroDialogHelper.showMessage(
            context = this,
            title = "Transaction Details",
            subtitle = txnId,
            message = "ID: $txnId\nPassenger: $name\nTime: $time\nRoute: $route\nPayment Method: $method\nAmount: $fare\nStatus: $status",
            positiveText = "Print Receipt",
            negativeText = "Close",
            iconRes = R.drawable.ic_rupee_icon,
            onPositive = {
                Toast.makeText(this, "Receipt generated for $txnId", Toast.LENGTH_SHORT).show()
            }
        )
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
