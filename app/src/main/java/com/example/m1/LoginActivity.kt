package com.example.m1

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.m1.db.MetroDatabaseHelper

class LoginActivity : AppCompatActivity() {

    private lateinit var etPhone: EditText
    private lateinit var tvPhoneError: TextView
    private lateinit var btnSendOtp: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        etPhone = findViewById(R.id.et_phone_number)
        tvPhoneError = findViewById(R.id.tv_phone_error)
        btnSendOtp = findViewById(R.id.btn_send_otp)

        etPhone.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                tvPhoneError.visibility = View.GONE
                etPhone.setBackgroundResource(
                    if (etPhone.hasFocus()) R.drawable.bg_input_box_active else R.drawable.bg_input_box
                )
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        etPhone.setOnFocusChangeListener { _, hasFocus ->
            if (tvPhoneError.visibility != View.VISIBLE) {
                etPhone.setBackgroundResource(
                    if (hasFocus) R.drawable.bg_input_box_active else R.drawable.bg_input_box
                )
            }
        }

        btnSendOtp.setOnClickListener {
            val rawInput = etPhone.text.toString().trim()
            val digits10 = ValidationUtils.extractIndianMobile10(rawInput)

            when {
                digits10.isEmpty() -> {
                    showPhoneError("Please enter your mobile number")
                    return@setOnClickListener
                }
                digits10.length != 10 -> {
                    showPhoneError("Mobile number must be exactly 10 digits")
                    return@setOnClickListener
                }
                !ValidationUtils.isValidIndianMobile(digits10) -> {
                    showPhoneError("Enter a valid 10-digit Indian mobile number starting with 6–9")
                    return@setOnClickListener
                }
            }

            val e164Phone = "+91$digits10"
            val db = MetroDatabaseHelper.getInstance(this)
            val existingUser = db.getUserByMobile(e164Phone)

            if (existingUser == null) {
                showPhoneError("Number not registered. Redirecting to Register...")
                Toast.makeText(
                    this,
                    "Mobile number not found in records. Please register first.",
                    Toast.LENGTH_LONG
                ).show()
                startActivity(
                    Intent(this, RegisterActivity::class.java).apply {
                        putExtra("PREFILL_MOBILE", digits10)
                    }
                )
                return@setOnClickListener
            }

            if (existingUser.status.equals("Unactive", ignoreCase = true)) {
                showPhoneError("This account is currently inactive. Contact Metro Support.")
                return@setOnClickListener
            }

            sendOtp(e164Phone, existingUser.name)
        }

        findViewById<TextView>(R.id.tv_register_link).setOnClickListener {
            val typedDigits = ValidationUtils.extractIndianMobile10(etPhone.text.toString())
            val registerIntent = Intent(this, RegisterActivity::class.java)
            if (typedDigits.isNotEmpty()) {
                registerIntent.putExtra("PREFILL_MOBILE", typedDigits)
            }
            startActivity(registerIntent)
        }

        findViewById<View>(R.id.ll_admin_login_entry)?.setOnClickListener {
            startActivity(Intent(this, com.example.m1.admin.AdminLoginActivity::class.java))
        }
    }

    private fun sendOtp(phoneNumber: String, registeredUserName: String) {
        btnSendOtp.isEnabled = false
        btnSendOtp.text = "Sending OTP..."
        tvPhoneError.visibility = View.GONE

        TwoFactorOtpService.sendOtp(
            phoneNumber = phoneNumber,
            onSuccess = { sessionId ->
                if (isFinishing || isDestroyed) return@sendOtp
                btnSendOtp.isEnabled = true
                btnSendOtp.text = "Send OTP"
                Toast.makeText(this, "4-digit OTP sent to $phoneNumber", Toast.LENGTH_SHORT).show()

                val verifyIntent = Intent(this, VerifyOtpActivity::class.java).apply {
                    putExtra("PHONE_NUMBER", phoneNumber)
                    putExtra("SESSION_ID", sessionId)
                    putExtra("USER_NAME", registeredUserName)
                    putExtra("IS_REGISTRATION", false)
                    putExtra("NEXT_ACTIVITY", intent.getStringExtra("NEXT_ACTIVITY"))
                    putExtra("FROM_STATION", intent.getStringExtra("FROM_STATION"))
                    putExtra("TO_STATION", intent.getStringExtra("TO_STATION"))
                    putExtra("PASSENGERS", intent.getIntExtra("PASSENGERS", 1))
                    putExtra("JOURNEY_TYPE", intent.getStringExtra("JOURNEY_TYPE"))
                    putExtra("DATE", intent.getStringExtra("DATE"))
                    putExtra("FARE", intent.getDoubleExtra("FARE", 25.0))
                }
                startActivity(verifyIntent)
            },
            onError = { errorMessage ->
                if (isFinishing || isDestroyed) return@sendOtp
                btnSendOtp.isEnabled = true
                btnSendOtp.text = "Send OTP"
                showPhoneError(errorMessage)
                Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
            }
        )
    }

    private fun showPhoneError(message: String) {
        tvPhoneError.text = message
        tvPhoneError.visibility = View.VISIBLE
        etPhone.setBackgroundResource(R.drawable.bg_input_box_error)
        etPhone.requestFocus()
    }
}
