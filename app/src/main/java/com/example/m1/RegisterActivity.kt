package com.example.m1

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity

class RegisterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val ivBack = findViewById<ImageView>(R.id.iv_back)
        val etFullName = findViewById<EditText>(R.id.et_full_name)
        val etMobile = findViewById<EditText>(R.id.et_mobile)
        val btnRegister = findViewById<Button>(R.id.btn_register)

        ivBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        btnRegister.setOnClickListener {
            val phone = etMobile.text?.toString()?.trim() ?: ""
            val formattedPhone = if (phone.isNotEmpty()) "+91 $phone" else "+91 98765 43210"

            val intent = Intent(this, VerifyOtpActivity::class.java).apply {
                putExtra("PHONE_NUMBER", formattedPhone)
            }
            startActivity(intent)
        }
    }
}
