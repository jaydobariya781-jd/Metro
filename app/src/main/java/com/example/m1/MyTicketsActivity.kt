package com.example.m1

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/**
 * MyTicketsActivity
 * Bridges backwards compatibility to MainActivity's TicketsFragment,
 * enabling single-activity tab management while honoring external intent callers.
 */
class MyTicketsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val targetIntent = Intent(this, MainActivity::class.java).apply {
            putExtra("TARGET_TAB", "TICKETS")
            putExtra("SELECT_TAB", intent.getStringExtra("SELECT_TAB"))
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(targetIntent)
        finish()
    }
}
