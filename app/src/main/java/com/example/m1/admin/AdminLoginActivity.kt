package com.example.m1.admin

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.example.m1.R
import com.example.m1.TwoFactorOtpService
import com.example.m1.ValidationUtils
import com.example.m1.VerifyOtpActivity
import com.example.m1.db.MetroDatabaseHelper
import com.google.android.material.button.MaterialButton

/**
 * Admin Console Login Activity using 4-digit SMS OTP via 2Factor.in.
 */
class AdminLoginActivity : AppCompatActivity() {

    private lateinit var etPhone: EditText
    private lateinit var tvError: TextView
    private lateinit var btnSendOtp: MaterialButton
    private lateinit var tvSavedMobileHint: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (MetroDatabaseHelper.getInstance(this).isAdminLoggedIn()) {
            startActivity(Intent(this, AdminActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_admin_login)

        initViews()
        setupListeners()
        AdminThemeHelper.applyTheme(this)
    }

    override fun onResume() {
        super.onResume()
        AdminThemeHelper.applyTheme(this)
    }

    private fun initViews() {
        etPhone = findViewById(R.id.et_admin_phone)
        tvError = findViewById(R.id.tv_admin_login_error)
        btnSendOtp = findViewById(R.id.btn_admin_send_otp)
        tvSavedMobileHint = findViewById(R.id.tv_saved_admin_mobile_hint)

        val savedMobile = MetroDatabaseHelper.getInstance(this)
            .getAdminSetting(MetroDatabaseHelper.KEY_ADMIN_MOBILE, "+91 97244 35691")
        tvSavedMobileHint.text = savedMobile
    }

    private fun setupListeners() {
        findViewById<ImageView>(R.id.iv_admin_login_back)?.setOnClickListener {
            finish()
        }

        etPhone.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                tvError.visibility = View.GONE
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        findViewById<CardView>(R.id.card_admin_mobile_hint)?.setOnClickListener {
            val digits = tvSavedMobileHint.text.toString()
                .replace("+91", "")
                .replace(" ", "")
                .replace("-", "")
                .takeLast(10)
            etPhone.setText(digits)
            etPhone.setSelection(digits.length)
            tvError.visibility = View.GONE
        }

        btnSendOtp.setOnClickListener {
            sendAdminOtp()
        }
    }

    private fun sendAdminOtp() {
        val rawNumber = etPhone.text?.toString()?.trim().orEmpty()
        val number = ValidationUtils.extractIndianMobile10(rawNumber)

        if (!ValidationUtils.isValidIndianMobile(number)) {
            tvError.text = if (number.isEmpty()) {
                "Please enter Admin mobile number"
            } else {
                "Please enter a valid 10-digit Indian mobile number"
            }
            tvError.visibility = View.VISIBLE
            etPhone.requestFocus()
            return
        }

        val e164Phone = "+91$number"
        btnSendOtp.isEnabled = false
        btnSendOtp.text = "Sending OTP..."
        tvError.visibility = View.GONE

        TwoFactorOtpService.sendOtp(
            phoneNumber = e164Phone,
            onSuccess = { sessionId ->
                if (isFinishing || isDestroyed) return@sendOtp
                btnSendOtp.isEnabled = true
                btnSendOtp.text = "Send 4-Digit OTP"
                Toast.makeText(this, "4-digit Admin OTP sent to $e164Phone", Toast.LENGTH_SHORT).show()

                val verifyIntent = Intent(this, VerifyOtpActivity::class.java).apply {
                    putExtra("PHONE_NUMBER", e164Phone)
                    putExtra("SESSION_ID", sessionId)
                    putExtra("NEXT_ACTIVITY", "ADMIN")
                }
                startActivity(verifyIntent)
                finish()
            },
            onError = { errorMessage ->
                if (isFinishing || isDestroyed) return@sendOtp
                btnSendOtp.isEnabled = true
                btnSendOtp.text = "Send 4-Digit OTP"
                tvError.text = errorMessage
                tvError.visibility = View.VISIBLE
                Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
            }
        )
    }
}
