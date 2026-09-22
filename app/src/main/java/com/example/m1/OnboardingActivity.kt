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

        // Skip to Login
        findViewById<TextView>(R.id.tv_skip).setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        // Next to Onboarding Screen 3 (Live Train Status)
        findViewById<Button>(R.id.btn_next).setOnClickListener {
            startActivity(Intent(this, Onboarding3Activity::class.java))
        }
    }
}
