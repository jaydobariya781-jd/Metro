package com.example.m1

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView

class MainActivity : AppCompatActivity() {

    private lateinit var llRecentTicketsContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_home)

        llRecentTicketsContainer = findViewById(R.id.ll_recent_tickets_container)

        setupListeners()
        loadRecentTickets()
    }

    override fun onResume() {
        super.onResume()
        loadRecentTickets()
    }

    private fun setupListeners() {
        val openBooking = {
            startActivity(Intent(this, BookTicketActivity::class.java))
        }

        // 2x2 Feature Grid
        findViewById<CardView>(R.id.card_book_ticket)?.setOnClickListener { openBooking() }

        findViewById<CardView>(R.id.card_my_tickets)?.setOnClickListener {
            startActivity(Intent(this, MyTicketsActivity::class.java))
        }

        findViewById<CardView>(R.id.card_route_map)?.setOnClickListener {
            startActivity(Intent(this, MapActivity::class.java))
        }

        findViewById<CardView>(R.id.card_profile_menu)?.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        // Notification Icon
        findViewById<ImageView>(R.id.iv_notification)?.setOnClickListener {
            Toast.makeText(this, "Ahmedabad Metro: Trains running on time", Toast.LENGTH_SHORT).show()
        }

        // User Avatar click opens profile
        findViewById<ImageView>(R.id.iv_avatar)?.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        // Recent Bookings - See All
        findViewById<TextView>(R.id.tv_see_all)?.setOnClickListener {
            startActivity(Intent(this, MyTicketsActivity::class.java))
        }

        // Bottom Navigation
        findViewById<LinearLayout>(R.id.nav_home)?.setOnClickListener {
            // Already on home
        }

        findViewById<LinearLayout>(R.id.nav_tickets)?.setOnClickListener {
            startActivity(Intent(this, MyTicketsActivity::class.java))
        }

        findViewById<LinearLayout>(R.id.nav_map)?.setOnClickListener {
            startActivity(Intent(this, MapActivity::class.java))
        }

        findViewById<LinearLayout>(R.id.nav_profile)?.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
    }

    private fun loadRecentTickets() {
        llRecentTicketsContainer.removeAllViews()
        val tickets = TicketManager.getAllTickets(this).take(2)
        val inflater = LayoutInflater.from(this)

        for (ticket in tickets) {
            val cardView = inflater.inflate(R.layout.item_ticket_card, llRecentTicketsContainer, false)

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

            llRecentTicketsContainer.addView(cardView)
        }
    }
}