package com.example.m1

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class BookTicketActivity : AppCompatActivity() {

    private lateinit var spinnerFrom: Spinner
    private lateinit var spinnerTo: Spinner
    private lateinit var rgJourneyType: RadioGroup
    private lateinit var rbReturn: RadioButton
    private lateinit var tvSelectedDate: TextView
    private lateinit var tvPassengerCount: TextView
    private lateinit var tvFareBreakdownLabel: TextView
    private lateinit var tvFareBreakdownAmount: TextView
    private lateinit var tvTotalFare: TextView
    private lateinit var tvBarTotalFare: TextView

    private var passengerCount = 1
    private var selectedDate = ""
    private var calculatedFare = 25.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_book_ticket)

        findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            finish()
        }

        spinnerFrom = findViewById(R.id.spinner_from)
        spinnerTo = findViewById(R.id.spinner_to)
        rgJourneyType = findViewById(R.id.rg_journey_type)
        rbReturn = findViewById(R.id.rb_return)
        tvSelectedDate = findViewById(R.id.tv_selected_date)
        tvPassengerCount = findViewById(R.id.tv_passenger_count)
        tvFareBreakdownLabel = findViewById(R.id.tv_fare_breakdown_label)
        tvFareBreakdownAmount = findViewById(R.id.tv_fare_breakdown_amount)
        tvTotalFare = findViewById(R.id.tv_total_fare)
        tvBarTotalFare = findViewById(R.id.tv_bar_total_fare)

        setupSpinners()
        setupDatePicker()
        setupPassengerCounter()
        setupListeners()
        updateFare()
    }

    private fun setupSpinners() {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            MetroData.STATIONS
        )
        spinnerFrom.adapter = adapter
        spinnerTo.adapter = adapter

        // Set realistic initial selections
        val fromPos = MetroData.STATIONS.indexOf("Old High Court").coerceAtLeast(0)
        val toPos = MetroData.STATIONS.indexOf("Vastral Gam").coerceAtLeast(1)
        spinnerFrom.setSelection(fromPos)
        spinnerTo.setSelection(toPos)

        val spinnerListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p0: AdapterView<*>?, p1: View?, p2: Int, p3: Long) {
                updateFare()
            }
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }
        spinnerFrom.onItemSelectedListener = spinnerListener
        spinnerTo.onItemSelectedListener = spinnerListener

        findViewById<ImageView>(R.id.btn_swap_stations).setOnClickListener {
            val fromIndex = spinnerFrom.selectedItemPosition
            val toIndex = spinnerTo.selectedItemPosition
            spinnerFrom.setSelection(toIndex)
            spinnerTo.setSelection(fromIndex)
            updateFare()
        }
    }

    private fun setupDatePicker() {
        val calendar = Calendar.getInstance()
        val format = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        selectedDate = format.format(calendar.time)
        tvSelectedDate.text = "Today ($selectedDate)"

        findViewById<LinearLayout>(R.id.ll_date_picker).setOnClickListener {
            val dpd = DatePickerDialog(
                this,
                { _, year, month, day ->
                    val chosen = Calendar.getInstance()
                    chosen.set(year, month, day)
                    selectedDate = format.format(chosen.time)
                    tvSelectedDate.text = selectedDate
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )
            dpd.datePicker.minDate = System.currentTimeMillis()
            dpd.show()
        }
    }

    private fun setupPassengerCounter() {
        findViewById<ImageView>(R.id.btn_minus_passenger).setOnClickListener {
            if (passengerCount > 1) {
                passengerCount--
                tvPassengerCount.text = passengerCount.toString()
                updateFare()
            }
        }

        findViewById<ImageView>(R.id.btn_plus_passenger).setOnClickListener {
            if (passengerCount < 6) {
                passengerCount++
                tvPassengerCount.text = passengerCount.toString()
                updateFare()
            }
        }
    }

    private fun setupListeners() {
        rgJourneyType.setOnCheckedChangeListener { _, _ ->
            updateFare()
        }

        findViewById<Button>(R.id.btn_proceed_payment).setOnClickListener {
            val from = spinnerFrom.selectedItem?.toString() ?: ""
            val to = spinnerTo.selectedItem?.toString() ?: ""

            if (from == to) {
                Toast.makeText(this, "Please select different From and To stations!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val isReturn = rbReturn.isChecked
            val journeyType = if (isReturn) "Return Journey" else "Single Journey"

            val intent = Intent(this, PaymentActivity::class.java).apply {
                putExtra("FROM_STATION", from)
                putExtra("TO_STATION", to)
                putExtra("PASSENGERS", passengerCount)
                putExtra("JOURNEY_TYPE", journeyType)
                putExtra("DATE", selectedDate)
                putExtra("FARE", calculatedFare)
            }
            startActivity(intent)
        }
    }

    private fun updateFare() {
        val from = spinnerFrom.selectedItem?.toString() ?: ""
        val to = spinnerTo.selectedItem?.toString() ?: ""
        val isReturn = rbReturn.isChecked

        calculatedFare = MetroData.calculateFare(from, to, passengerCount, isReturn)

        val passLabel = if (passengerCount == 1) "1 Passenger" else "$passengerCount Passengers"
        val returnLabel = if (isReturn) " (Return)" else ""
        tvFareBreakdownLabel.text = "Base Fare ($passLabel$returnLabel)"
        val fareText = "₹${"%.2f".format(calculatedFare)}"
        tvFareBreakdownAmount.text = fareText
        tvTotalFare.text = fareText
        tvBarTotalFare.text = fareText
    }
}
