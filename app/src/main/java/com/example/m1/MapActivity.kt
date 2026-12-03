package com.example.m1

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/**
 * MapActivity
 * Bridges backwards compatibility to MainActivity's MapFragment,
 * enabling single-activity tab management while honoring external intent callers.
 */
class MapActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val targetIntent = Intent(this, MainActivity::class.java).apply {
            putExtra("TARGET_TAB", "MAP")
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(targetIntent)
        finish()
    }
}
