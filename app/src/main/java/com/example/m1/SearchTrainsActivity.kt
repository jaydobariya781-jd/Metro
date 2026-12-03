package com.example.m1

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.google.android.material.button.MaterialButton

class SearchTrainsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search_trains)

        // Back button
        findViewById<ImageView>(R.id.btn_back)?.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        // Station Swap button
        val tvStart = findViewById<TextView>(R.id.tv_start_station)
        val tvEnd = findViewById<TextView>(R.id.tv_end_station)
        findViewById<ImageView>(R.id.btn_swap)?.setOnClickListener {
            val temp = tvStart.text
            tvStart.text = tvEnd.text
            tvEnd.text = temp
        }

        // Navigate to Book QR Ticket with selected stations
        val openBooking = {
            val intent = Intent(this, BookQrTicketActivity::class.java).apply {
                putExtra("FROM_STATION", tvStart.text.toString())
                putExtra("TO_STATION", tvEnd.text.toString())
            }
            startActivity(intent)
        }

        findViewById<MaterialButton>(R.id.btn_book1)?.setOnClickListener { openBooking() }
        findViewById<MaterialButton>(R.id.btn_book2)?.setOnClickListener { openBooking() }
        findViewById<CardView>(R.id.card_train1)?.setOnClickListener { openBooking() }
        findViewById<CardView>(R.id.card_train2)?.setOnClickListener { openBooking() }
        findViewById<LinearLayout>(R.id.btn_pay_now)?.setOnClickListener { openBooking() }
    }
}
