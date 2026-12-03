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

    override fun onResume() {
        super.onResume()
        refreshStationsFromDb()
    }

    private fun setupSpinners() {
        val activeStations = MetroData.getActiveStations()
        bindStationAdapters(
            activeStations = activeStations,
            selectedFrom = intent.getStringExtra("FROM_STATION")?.takeIf { it.isNotBlank() } ?: "Old High Court",
            selectedTo = "Vastral Gam"
        )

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

    private fun refreshStationsFromDb() {
        val currentFrom = spinnerFrom.selectedItem?.toString()
        val currentTo = spinnerTo.selectedItem?.toString()
        val latestStations = MetroData.getActiveStations()
        bindStationAdapters(
            activeStations = latestStations,
            selectedFrom = currentFrom ?: "Old High Court",
            selectedTo = currentTo ?: "Vastral Gam"
        )
        updateFare()
    }

    private fun bindStationAdapters(
        activeStations: Array<String>,
        selectedFrom: String,
        selectedTo: String
    ) {
        val isDark = UserThemeHelper.isDarkModeEnabled(this)
        val adapter = object : ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_item,
            activeStations
        ) {
            override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
                return super.getView(position, convertView, parent).also { view ->
                    (view as? TextView)?.apply {
                        setTextColor(android.graphics.Color.parseColor(if (isDark) "#F1F5F9" else "#0F172A"))
                        textSize = 15f
                        setTypeface(null, android.graphics.Typeface.BOLD)
                    }
                }
            }
        }
        spinnerFrom.adapter = adapter
        spinnerTo.adapter = adapter

        val fromPos = activeStations.indexOfFirst { it.equals(selectedFrom, ignoreCase = true) }.coerceAtLeast(0)
        var toPos = activeStations.indexOfFirst { it.equals(selectedTo, ignoreCase = true) }
            .let { if (it >= 0) it else 1.coerceAtMost(activeStations.lastIndex) }
        if (toPos == fromPos && activeStations.size > 1) {
            toPos = (fromPos + 1) % activeStations.size
        }
        spinnerFrom.setSelection(fromPos)
        spinnerTo.setSelection(toPos)

        val stationList = activeStations.toList()
        MetroDialogHelper.attachStationDropdown(
            context = this,
            spinner = spinnerFrom,
            title = "Select From Station",
            stationNames = stationList,
            originLatLng = UserLocationHelper.cachedLatLng
        )
        MetroDialogHelper.attachStationDropdown(
            context = this,
            spinner = spinnerTo,
            title = "Select To Station",
            stationNames = stationList,
            originLatLng = UserLocationHelper.cachedLatLng
        )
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
            MetroDialogHelper.applyDatePickerStyle(this, dpd)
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
            val from = spinnerFrom.selectedItem?.toString()?.trim() ?: ""
            val to = spinnerTo.selectedItem?.toString()?.trim() ?: ""

            if (from.isEmpty() || to.isEmpty()) {
                MetroDialogHelper.showMessage(
                    context = this,
                    title = "Select Stations",
                    message = "Please choose both your origin and destination metro stations.",
                    tone = MetroDialogHelper.Tone.WARNING,
                    iconRes = R.drawable.ic_train
                )
                return@setOnClickListener
            }

            if (from.equals(to, ignoreCase = true)) {
                MetroDialogHelper.showMessage(
                    context = this,
                    title = "Invalid Route",
                    message = "Origin and destination stations cannot be the same. Please select two different stations.",
                    tone = MetroDialogHelper.Tone.WARNING,
                    iconRes = R.drawable.ic_train
                )
                return@setOnClickListener
            }

            if (passengerCount !in 1..6 || calculatedFare <= 0.0) {
                Toast.makeText(this, "Please select a valid passenger count", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val isReturn = rbReturn.isChecked
            val journeyType = if (isReturn) "Return Journey" else "Single Journey"

            Toast.makeText(this, "OTP sent to registered mobile number!", Toast.LENGTH_SHORT).show()

            val intent = Intent(this, PaymentOtpActivity::class.java).apply {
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
        tvFareBreakdownLabel.text = UserLanguageHelper.localizeString(this, "Base Fare ($passLabel$returnLabel)")
        val fareText = "₹${"%.2f".format(calculatedFare)}"
        tvFareBreakdownAmount.text = fareText
        tvTotalFare.text = fareText
        tvBarTotalFare.text = fareText
    }
}
