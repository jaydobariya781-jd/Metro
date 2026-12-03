package com.example.m1

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class OnboardingActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        // Skip to Login (Marks onboarding completed so it never opens again)
        findViewById<TextView>(R.id.tv_skip).setOnClickListener {
            TicketManager.setOnboardingCompleted(this)
            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        }

        // Next to Onboarding Screen 3 (Live Train Status)
        findViewById<Button>(R.id.btn_next).setOnClickListener {
            startActivity(Intent(this, Onboarding3Activity::class.java))
        }
    }
}
