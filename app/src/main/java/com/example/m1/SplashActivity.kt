package com.example.m1

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private var isNavigated = false

    private val navigateRunnable = Runnable {
        navigateToNext()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // Tap screen to skip splash immediately
        findViewById<View>(R.id.splash_root)?.setOnClickListener {
            navigateToNext()
        }

        // Auto navigate after 2 seconds
        handler.postDelayed(navigateRunnable, 2000)
    }

    private fun navigateToNext() {
        if (!isNavigated) {
            isNavigated = true
            handler.removeCallbacks(navigateRunnable)

            val intent = when {
                // When app is installed, onboarding screens open one time only
                !TicketManager.isOnboardingCompleted(this) -> {
                    Intent(this, OnboardingActivity::class.java)
                }
                // Subsequent launches: directly to MainActivity if user is logged in
                TicketManager.isLoggedIn(this) -> {
                    Intent(this, MainActivity::class.java)
                }
                // Subsequent launches: directly to LoginActivity if not logged in
                else -> {
                    Intent(this, LoginActivity::class.java)
                }
            }
            startActivity(intent)
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(navigateRunnable)
    }
}
