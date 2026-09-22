package com.example.m1

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView

class MapActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map)

        setupNearbyStations()
        setupBottomNav()
    }

    private fun setupNearbyStations() {
        findViewById<CardView>(R.id.card_station_old_high_court).setOnClickListener {
            val intent = Intent(this, BookTicketActivity::class.java)
            startActivity(intent)
        }

        findViewById<CardView>(R.id.card_station_sabarmati).setOnClickListener {
            val intent = Intent(this, BookTicketActivity::class.java)
            startActivity(intent)
        }

        findViewById<TextView>(R.id.tv_see_all_nearby).setOnClickListener {
            Toast.makeText(this, "Showing all 22 Ahmedabad Metro stations", Toast.LENGTH_SHORT).show()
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
            startActivity(Intent(this, MyTicketsActivity::class.java))
            finish()
        }

        findViewById<LinearLayout>(R.id.nav_map).setOnClickListener {
            // Already here
        }

        findViewById<LinearLayout>(R.id.nav_profile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
        }
    }
}
