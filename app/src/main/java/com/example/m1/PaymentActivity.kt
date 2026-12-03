package com.example.m1

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class PaymentActivity : AppCompatActivity() {

    private lateinit var tvSummaryRoute: TextView
    private lateinit var tvSummaryDetails: TextView
    private lateinit var tvSummaryFare: TextView
    private lateinit var tvSummaryTotal: TextView
    private lateinit var tvBarPaymentAmount: TextView
    private lateinit var btnPayNow: Button
    private lateinit var layoutProcessing: View
    private lateinit var rbUpi: RadioButton
    private lateinit var rbCard: RadioButton
    private lateinit var rbNetbanking: RadioButton

    private var fromStation = "Old High Court"
    private var toStation = "Vastral Gam"
    private var passengers = 1
    private var journeyType = "Single Journey"
    private var date = "Today"
    private var fare = 25.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_payment)

        fromStation = intent.getStringExtra("FROM_STATION") ?: "Old High Court"
        toStation = intent.getStringExtra("TO_STATION") ?: "Vastral Gam"
        passengers = intent.getIntExtra("PASSENGERS", 1)
        journeyType = intent.getStringExtra("JOURNEY_TYPE") ?: "Single Journey"
        date = intent.getStringExtra("DATE") ?: "Today"
        fare = intent.getDoubleExtra("FARE", 25.0)

        initViews()
        displayData()
        setupListeners()
    }

    private fun initViews() {
        findViewById<ImageView>(R.id.btn_payment_back).setOnClickListener { finish() }
        tvSummaryRoute = findViewById(R.id.tv_summary_route)
        tvSummaryDetails = findViewById(R.id.tv_summary_details)
        tvSummaryFare = findViewById(R.id.tv_summary_fare)
        tvSummaryTotal = findViewById(R.id.tv_summary_total)
        tvBarPaymentAmount = findViewById(R.id.tv_bar_payment_amount)
        btnPayNow = findViewById(R.id.btn_pay_now)
        layoutProcessing = findViewById(R.id.layout_processing)
        rbUpi = findViewById(R.id.rb_upi)
        rbCard = findViewById(R.id.rb_card)
        rbNetbanking = findViewById(R.id.rb_netbanking)
    }

    private fun displayData() {
        tvSummaryRoute.text = "$fromStation → $toStation"
        val passText = if (passengers == 1) "1 Passenger" else "$passengers Passengers"
        tvSummaryDetails.text = "$passText • $journeyType • $date"
        val formattedFare = "₹${"%.2f".format(fare)}"
        tvSummaryFare.text = formattedFare
        tvSummaryTotal.text = formattedFare
        tvBarPaymentAmount.text = formattedFare
        btnPayNow.text = "Pay $formattedFare Now ✓"
    }

    private fun setupListeners() {
        btnPayNow.setOnClickListener {
            if (!rbUpi.isChecked && !rbCard.isChecked && !rbNetbanking.isChecked) {
                MetroDialogHelper.showMessage(
                    context = this,
                    title = "Payment Method Required",
                    message = "Please select UPI, Credit/Debit Card, or Net Banking to continue.",
                    tone = MetroDialogHelper.Tone.WARNING,
                    iconRes = R.drawable.ic_credit_card
                )
                return@setOnClickListener
            }
            if (fare <= 0.0 || passengers <= 0) {
                Toast.makeText(this, "Invalid booking amount or passenger count", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            btnPayNow.isEnabled = false
            processPayment()
        }
    }

    private fun processPayment() {
        layoutProcessing.visibility = View.VISIBLE

        val paymentMethod = when {
            rbCard.isChecked -> "Credit/Debit Card"
            rbNetbanking.isChecked -> "Net Banking"
            rbUpi.isChecked -> "UPI"
            else -> "Cash at Counter"
        }

        val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val currentTime = timeFormat.format(Calendar.getInstance().time)

        // Unique Ticket ID e.g. AMD202609220001
        val dateCompact = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Calendar.getInstance().time)
        val randomSuffix = (1000..9999).random()
        val ticketId = "AMD${dateCompact}$randomSuffix"

        val qrContent = "TicketID: $ticketId\n" +
                "From: $fromStation\n" +
                "To: $toStation\n" +
                "Passengers: $passengers\n" +
                "Fare: ₹${"%.2f".format(fare)}\n" +
                "Status: PAID"

        val ticket = TicketModel(
            ticketId = ticketId,
            fromStation = fromStation,
            toStation = toStation,
            passengers = passengers,
            ticketType = journeyType,
            date = date,
            time = currentTime,
            fare = fare,
            status = "PAID",
            paymentMethod = paymentMethod,
            qrData = qrContent
        )

        TicketManager.saveTicket(this, ticket)

        Handler(Looper.getMainLooper()).postDelayed({
            layoutProcessing.visibility = View.GONE
            Toast.makeText(this, "Payment Successful ✓", Toast.LENGTH_SHORT).show()

            val intent = Intent(this, BookingSuccessActivity::class.java).apply {
                putExtra("TICKET_ID", ticketId)
            }
            startActivity(intent)
            finish()
        }, 1300)
    }
}
