package com.example.m1

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class VerifyOtpActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_verify_otp)

        val ivBack = findViewById<ImageView>(R.id.iv_back)
        val tvPhone = findViewById<TextView>(R.id.tv_phone_number)
        val btnVerify = findViewById<Button>(R.id.btn_verify)
        val llResend = findViewById<LinearLayout>(R.id.ll_resend)

        val phone = intent.getStringExtra("PHONE_NUMBER") ?: "+91 98765 43210"
        tvPhone.text = phone

        ivBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        val otpBoxes = arrayOf(
            findViewById<EditText>(R.id.et_otp1),
            findViewById<EditText>(R.id.et_otp2),
            findViewById<EditText>(R.id.et_otp3),
            findViewById<EditText>(R.id.et_otp4),
            findViewById<EditText>(R.id.et_otp5),
            findViewById<EditText>(R.id.et_otp6)
        )

        // Pre-fill demo OTP 123456 for convenience
        val defaultDigits = arrayOf("1", "2", "3", "4", "5", "6")
        for (i in otpBoxes.indices) {
            otpBoxes[i].setText(defaultDigits[i])
        }

        // Auto focus jumping
        for (i in otpBoxes.indices) {
            otpBoxes[i].addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    if (!s.isNullOrEmpty() && i < otpBoxes.size - 1) {
                        otpBoxes[i + 1].requestFocus()
                    }
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }

        btnVerify.setOnClickListener {
            val enteredOtp = otpBoxes.joinToString("") { it.text.toString().trim() }
            if (enteredOtp == "123456") {
                TicketManager.setLoggedIn(this, phone)
                Toast.makeText(this, "OTP Verified Successfully!", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
                finish()
            } else {
                Toast.makeText(this, "Incorrect OTP! For demo/test enter 123456", Toast.LENGTH_LONG).show()
                otpBoxes.forEach { it.setText("") }
                otpBoxes[0].requestFocus()
            }
        }

        llResend.setOnClickListener {
            Toast.makeText(this, "Demo OTP is 123456 sent to $phone", Toast.LENGTH_SHORT).show()
            for (i in otpBoxes.indices) {
                otpBoxes[i].setText(defaultDigits[i])
            }
        }
    }
}
