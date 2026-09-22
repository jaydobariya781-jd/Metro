package com.example.m1

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class BookingSuccessActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_booking_success)

        val ticketId = intent.getStringExtra("TICKET_ID")
        val ticket = if (!ticketId.isNullOrEmpty()) {
            TicketManager.getTicketById(this, ticketId)
        } else {
            TicketManager.getAllTickets(this).firstOrNull()
        }

        bindTicketData(ticket)
        setupActions()
    }

    private fun bindTicketData(ticket: TicketModel?) {
        if (ticket == null) return

        findViewById<TextView>(R.id.tv_from_station).text = ticket.fromStation
        findViewById<TextView>(R.id.tv_to_station).text = ticket.toStation
        findViewById<TextView>(R.id.tv_booking_ref).text = "Ticket ID: ${ticket.ticketId}"
        findViewById<TextView>(R.id.tv_ticket_type).text = ticket.ticketType.uppercase()
        val passLabel = if (ticket.passengers == 1) "1 Passenger" else "${ticket.passengers} Passengers"
        findViewById<TextView>(R.id.tv_passengers).text = passLabel
        findViewById<TextView>(R.id.tv_amount_paid).text = "₹${"%.2f".format(ticket.fare)}"
        findViewById<TextView>(R.id.tv_booking_date).text = "${ticket.date} • ${ticket.time}"

        // Dynamic QR code generation
        val qrImageView = findViewById<ImageView>(R.id.iv_qr_code)
        try {
            val qrContent = if (ticket.qrData.isNotEmpty()) {
                ticket.qrData
            } else {
                "TicketID: ${ticket.ticketId}\nFrom: ${ticket.fromStation}\nTo: ${ticket.toStation}\nPassengers: ${ticket.passengers}\nFare: ₹${ticket.fare}\nStatus: PAID"
            }
            val qrBitmap = QrCodeHelper.generateQrCode(qrContent, 512)
            qrImageView.setImageBitmap(qrBitmap)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun setupActions() {
        // Save button
        findViewById<LinearLayout>(R.id.btn_save).setOnClickListener {
            Toast.makeText(this, "Ticket QR Code saved to phone storage!", Toast.LENGTH_SHORT).show()
        }

        // View My Tickets button
        findViewById<LinearLayout>(R.id.btn_view_my_tickets).setOnClickListener {
            startActivity(Intent(this, MyTicketsActivity::class.java))
            finish()
        }

        // Go to Home button
        findViewById<LinearLayout>(R.id.btn_go_home).setOnClickListener {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(intent)
            finish()
        }
    }
}
