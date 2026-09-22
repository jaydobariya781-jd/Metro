package com.example.m1

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val etPhone = findViewById<EditText>(R.id.et_phone_number)
        val btnSendOtp = findViewById<Button>(R.id.btn_send_otp)
        val tvRegister = findViewById<TextView>(R.id.tv_register_link)

        btnSendOtp.setOnClickListener {
            val phone = etPhone.text?.toString()?.trim() ?: ""
            if (phone.length != 10) {
                etPhone.error = "Enter a valid 10-digit mobile number"
                Toast.makeText(this, "Please enter a valid 10-digit mobile number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val formattedPhone = "+91 $phone"

            val intent = Intent(this, VerifyOtpActivity::class.java).apply {
                putExtra("PHONE_NUMBER", formattedPhone)
            }
            startActivity(intent)
        }

        tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }
}
