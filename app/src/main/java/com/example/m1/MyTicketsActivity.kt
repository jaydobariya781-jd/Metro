package com.example.m1

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MyTicketsActivity : AppCompatActivity() {

    private lateinit var llTicketsContainer: LinearLayout
    private lateinit var tabActive: TextView
    private lateinit var tabHistory: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_tickets)

        llTicketsContainer = findViewById(R.id.ll_tickets_container)
        tabActive = findViewById(R.id.tab_active)
        tabHistory = findViewById(R.id.tab_history)

        setupTabs()
        setupBottomNav()

        findViewById<Button>(R.id.btn_book_new_ticket).setOnClickListener {
            startActivity(Intent(this, BookTicketActivity::class.java))
        }

        loadTickets()
    }

    override fun onResume() {
        super.onResume()
        loadTickets()
    }

    private fun setupTabs() {
        tabActive.setOnClickListener {
            tabActive.setBackgroundResource(R.drawable.bg_tab_selected)
            tabActive.setTextColor(Color.parseColor("#1A56C4"))
            tabHistory.setBackgroundColor(Color.TRANSPARENT)
            tabHistory.setTextColor(Color.parseColor("#888888"))
            loadTickets()
        }

        tabHistory.setOnClickListener {
            tabHistory.setBackgroundResource(R.drawable.bg_tab_selected)
            tabHistory.setTextColor(Color.parseColor("#1A56C4"))
            tabActive.setBackgroundColor(Color.TRANSPARENT)
            tabActive.setTextColor(Color.parseColor("#888888"))
            loadTickets()
        }
    }

    private fun loadTickets() {
        llTicketsContainer.removeAllViews()
        val tickets = TicketManager.getAllTickets(this)
        val inflater = LayoutInflater.from(this)

        if (tickets.isEmpty()) {
            val emptyTv = TextView(this).apply {
                text = "No metro tickets booked yet.\nClick '+ Book' to book your first ticket!"
                textSize = 14f
                setTextColor(Color.parseColor("#888888"))
                textAlignment = View.TEXT_ALIGNMENT_CENTER
                setPadding(0, 80, 0, 0)
            }
            llTicketsContainer.addView(emptyTv)
            return
        }

        for (ticket in tickets) {
            val cardView = inflater.inflate(R.layout.item_ticket_card, llTicketsContainer, false)

            cardView.findViewById<TextView>(R.id.tv_ticket_route).text =
                "${ticket.fromStation} → ${ticket.toStation}"

            val passLabel = if (ticket.passengers == 1) "1 Pass." else "${ticket.passengers} Pass."
            cardView.findViewById<TextView>(R.id.tv_ticket_datetime).text =
                "${ticket.date} • ${ticket.time} • $passLabel"

            cardView.findViewById<TextView>(R.id.tv_ticket_id).text =
                "ID: ${ticket.ticketId}"

            cardView.findViewById<TextView>(R.id.tv_ticket_fare).text =
                "₹${"%.2f".format(ticket.fare)}"

            val tvStatus = cardView.findViewById<TextView>(R.id.tv_ticket_status)
            tvStatus.text = ticket.status

            cardView.setOnClickListener {
                val intent = Intent(this, BookingSuccessActivity::class.java).apply {
                    putExtra("TICKET_ID", ticket.ticketId)
                }
                startActivity(intent)
            }

            llTicketsContainer.addView(cardView)
        }
    }

    private fun setupBottomNav() {
        findViewById<LinearLayout>(R.id.nav_home).setOnClickListener {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            startActivity(intent)
            finish()
        }

        findViewById<LinearLayout>(R.id.nav_tickets).setOnClickListener {
            // Already here
        }

        findViewById<LinearLayout>(R.id.nav_map).setOnClickListener {
            startActivity(Intent(this, MapActivity::class.java))
            finish()
        }

        findViewById<LinearLayout>(R.id.nav_profile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
        }
    }
}
