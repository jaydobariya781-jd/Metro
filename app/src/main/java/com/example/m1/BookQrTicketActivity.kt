package com.example.m1

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class BookQrTicketActivity : AppCompatActivity() {

    private var adultsCount = 1
    private var childrenCount = 0

    private val baseFarePerAdult = 23.0
    private val taxesAndFees = 2.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_book_qr_ticket)

        val fromStation = intent.getStringExtra("FROM_STATION")?.takeIf { it.isNotBlank() } ?: "Thaltej"
        val toStation = intent.getStringExtra("TO_STATION")?.takeIf { it.isNotBlank() } ?: "Vastral Gam"

        // Back button
        findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        val tvAdults = findViewById<TextView>(R.id.tv_adults_count)
        val tvChildren = findViewById<TextView>(R.id.tv_children_count)
        val tvBaseFareLabel = findViewById<TextView>(R.id.tv_base_fare_label)
        val tvBaseFareAmount = findViewById<TextView>(R.id.tv_base_fare_amount)
        val tvTaxes = findViewById<TextView>(R.id.tv_taxes_amount)
        val tvTotal = findViewById<TextView>(R.id.tv_total_amount)
        val tvPayAmount = findViewById<TextView>(R.id.tv_pay_amount)

        fun updateFare() {
            val totalPassengers = adultsCount + childrenCount
            val baseFare = adultsCount * baseFarePerAdult
            val taxes = if (totalPassengers > 0) taxesAndFees else 0.0
            val total = baseFare + taxes

            val adultLabel = if (adultsCount == 1) "Base Fare (1 Adult)" else "Base Fare ($adultsCount Adults)"
            val childLabel = if (childrenCount > 0) " + $childrenCount Child${if (childrenCount > 1) "ren" else ""}" else ""
            tvBaseFareLabel.text = adultLabel + childLabel
            tvBaseFareAmount.text = "\u20B9${"%.2f".format(baseFare)}"
            tvTaxes.text = "\u20B9${"%.2f".format(taxes)}"
            tvTotal.text = "\u20B9${"%.2f".format(total)}"
            tvPayAmount.text = "Pay \u20B9${"%.2f".format(total)} Now"
        }

        // Adults counter
        findViewById<ImageView>(R.id.btn_adults_minus).setOnClickListener {
            if (adultsCount > 1) {
                adultsCount--
                tvAdults.text = adultsCount.toString()
                updateFare()
            }
        }
        findViewById<ImageView>(R.id.btn_adults_plus).setOnClickListener {
            if (adultsCount < 9) {
                adultsCount++
                tvAdults.text = adultsCount.toString()
                updateFare()
            }
        }

        // Children counter
        findViewById<ImageView>(R.id.btn_children_minus).setOnClickListener {
            if (childrenCount > 0) {
                childrenCount--
                tvChildren.text = childrenCount.toString()
                updateFare()
            }
        }
        findViewById<ImageView>(R.id.btn_children_plus).setOnClickListener {
            if (childrenCount < 9) {
                childrenCount++
                tvChildren.text = childrenCount.toString()
                updateFare()
            }
        }

        // Pay Now button → save ticket to SQLite and navigate to Booking Success
        findViewById<LinearLayout>(R.id.btn_pay_now).setOnClickListener {
            val totalPassengers = (adultsCount + childrenCount).coerceAtLeast(1)
            val totalFare = (adultsCount * baseFarePerAdult) + taxesAndFees

            val now = Calendar.getInstance().time
            val dateFormatted = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(now)
            val timeFormatted = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(now)
            val dateCompact = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(now)
            val ticketId = "AMD$dateCompact${(1000..9999).random()}"

            val qrContent = "TicketID: $ticketId\n" +
                "From: $fromStation\n" +
                "To: $toStation\n" +
                "Passengers: $totalPassengers\n" +
                "Fare: ₹${"%.2f".format(totalFare)}\n" +
                "Status: PAID"

            val ticket = TicketModel(
                ticketId = ticketId,
                fromStation = fromStation,
                toStation = toStation,
                passengers = totalPassengers,
                ticketType = "QR Journey",
                date = dateFormatted,
                time = timeFormatted,
                fare = totalFare,
                status = "PAID",
                paymentMethod = "UPI",
                qrData = qrContent
            )
            TicketManager.saveTicket(this, ticket)

            val successIntent = Intent(this, BookingSuccessActivity::class.java).apply {
                putExtra("TICKET_ID", ticketId)
            }
            startActivity(successIntent)
            finish()
        }

        // Initial fare display
        updateFare()
    }
}
