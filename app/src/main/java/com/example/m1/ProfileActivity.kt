package com.example.m1

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class ProfileActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        val userPhone = TicketManager.getUserPhone(this)
        findViewById<TextView>(R.id.tv_profile_phone).text = userPhone

        setupMenuActions()
        setupBottomNav()
    }

    private fun setupMenuActions() {
        findViewById<LinearLayout>(R.id.row_my_tickets).setOnClickListener {
            startActivity(Intent(this, MyTicketsActivity::class.java))
        }

        findViewById<LinearLayout>(R.id.row_trip_history).setOnClickListener {
            startActivity(Intent(this, MyTicketsActivity::class.java))
        }

        findViewById<LinearLayout>(R.id.row_saved_stations).setOnClickListener {
            Toast.makeText(this, "Saved Stations: Old High Court, Vastral Gam, Thaltej", Toast.LENGTH_SHORT).show()
        }

        findViewById<LinearLayout>(R.id.row_payment_methods).setOnClickListener {
            Toast.makeText(this, "Payment Methods: UPI, Cards & Ahmedabad Metro Card", Toast.LENGTH_SHORT).show()
        }

        findViewById<LinearLayout>(R.id.row_settings).setOnClickListener {
            Toast.makeText(this, "Ahmedabad Metro App v1.0 • College Project Edition", Toast.LENGTH_SHORT).show()
        }

        findViewById<LinearLayout>(R.id.row_help).setOnClickListener {
            Toast.makeText(this, "Metro Helpline: 1800-419-4454 | help@gujaratmetrorail.com", Toast.LENGTH_LONG).show()
        }

        findViewById<Button>(R.id.btn_logout).setOnClickListener {
            TicketManager.logout(this)
            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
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
            startActivity(Intent(this, MapActivity::class.java))
            finish()
        }

        findViewById<LinearLayout>(R.id.nav_profile).setOnClickListener {
            // Already here
        }
    }
}
