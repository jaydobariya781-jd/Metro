package com.example.m1

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.m1.db.MetroDatabaseHelper

/**
 * 4-Digit OTP Verification Activity backed by 2Factor.in SMS API.
 */
class VerifyOtpActivity : AppCompatActivity() {

    private lateinit var ivBack: ImageView
    private lateinit var tvPhone: TextView
    private lateinit var tvDemoHint: TextView
    private lateinit var tvOtpError: TextView
    private lateinit var btnVerify: Button
    private lateinit var llResend: LinearLayout
    private lateinit var tvResendLabel: TextView
    private lateinit var tvTimer: TextView

    private lateinit var otpBoxes: Array<EditText>

    private var countDownTimer: CountDownTimer? = null
    private var sessionId: String = ""
    private var phoneNumber: String = ""
    private var isTimerExpired = false
    private var isVerifying = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_verify_otp)

        initViews()
        setupHeader()
        setupOtpInputBoxes()
        setupCountdownTimer()
        setupVerifyButton()

        sessionId = intent.getStringExtra("SESSION_ID")
            ?: intent.getStringExtra("VERIFICATION_ID")
            ?: ""
        phoneNumber = (intent.getStringExtra("PHONE_NUMBER") ?: "").replace(" ", "")

        tvPhone.text = phoneNumber
        tvDemoHint.visibility = View.GONE

        if (sessionId.isBlank() || phoneNumber.isBlank()) {
            showError("Verification session missing. Please request OTP again.")
            btnVerify.isEnabled = false
            if (phoneNumber.isNotBlank()) {
                countDownTimer?.cancel()
                isTimerExpired = true
                tvResendLabel.text = "Didn't receive code? "
                tvTimer.text = "Resend Now"
            }
        }
    }

    private fun initViews() {
        ivBack = findViewById(R.id.iv_back)
        tvPhone = findViewById(R.id.tv_phone_number)
        tvDemoHint = findViewById(R.id.tv_demo_otp_hint)
        tvOtpError = findViewById(R.id.tv_otp_error)
        btnVerify = findViewById(R.id.btn_verify)
        llResend = findViewById(R.id.ll_resend)
        tvResendLabel = findViewById(R.id.tv_resend_label)
        tvTimer = findViewById(R.id.tv_timer)

        otpBoxes = arrayOf(
            findViewById(R.id.et_otp1),
            findViewById(R.id.et_otp2),
            findViewById(R.id.et_otp3),
            findViewById(R.id.et_otp4)
        )
    }

    private fun setupHeader() {
        ivBack.setOnClickListener {
            finish()
        }
    }

    private fun setupOtpInputBoxes() {
        for (i in otpBoxes.indices) {
            val box = otpBoxes[i]

            box.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    hideError()

                    if (!s.isNullOrEmpty()) {
                        box.setBackgroundResource(R.drawable.bg_otp_box_active)
                        if (i < otpBoxes.lastIndex) {
                            otpBoxes[i + 1].requestFocus()
                        } else if (i == otpBoxes.lastIndex) {
                            val entered = otpBoxes.joinToString("") { it.text.toString().trim() }
                            if (entered.length == 4 && btnVerify.isEnabled && !isVerifying) {
                                btnVerify.performClick()
                            }
                        }
                    } else {
                        box.setBackgroundResource(R.drawable.bg_otp_box_inactive)
                    }
                }

                override fun afterTextChanged(s: Editable?) {}
            })

            box.setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_DOWN &&
                    keyCode == KeyEvent.KEYCODE_DEL &&
                    box.text.isEmpty() && i > 0
                ) {
                    otpBoxes[i - 1].text.clear()
                    otpBoxes[i - 1].requestFocus()
                    return@setOnKeyListener true
                }
                false
            }
        }

        otpBoxes[0].requestFocus()
    }

    private fun setupCountdownTimer() {
        startTimer(30)

        llResend.setOnClickListener {
            if (isTimerExpired) {
                resendOtp()
            }
        }
    }

    private fun startTimer(seconds: Long) {
        countDownTimer?.cancel()
        isTimerExpired = false

        countDownTimer = object : CountDownTimer(seconds * 1000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val sec = millisUntilFinished / 1000
                tvTimer.text = "00:${sec.toString().padStart(2, '0')}"
            }

            override fun onFinish() {
                isTimerExpired = true
                tvResendLabel.text = "Didn't receive code? "
                tvTimer.text = "Resend Now"
            }
        }.start()
    }

    private fun resendOtp() {
        val cleanPhone = phoneNumber.replace(" ", "")
        if (cleanPhone.isBlank()) {
            showError("Phone number is missing. Please go back and try again.")
            return
        }

        tvTimer.text = "Sending..."
        isTimerExpired = false

        TwoFactorOtpService.sendOtp(
            phoneNumber = cleanPhone,
            onSuccess = { newSessionId ->
                if (isFinishing || isDestroyed) return@sendOtp
                sessionId = newSessionId
                resetVerifyButton()
                clearOtpBoxes()
                hideError()
                tvResendLabel.text = "Resend OTP in "
                startTimer(30)
                Toast.makeText(this, "New 4-digit OTP sent successfully", Toast.LENGTH_SHORT).show()
            },
            onError = { errorMessage ->
                if (isFinishing || isDestroyed) return@sendOtp
                isTimerExpired = true
                tvResendLabel.text = "Didn't receive code? "
                tvTimer.text = "Resend Now"
                showError(errorMessage)
            }
        )
    }

    private fun clearOtpBoxes() {
        otpBoxes.forEach {
            it.text.clear()
            it.setBackgroundResource(R.drawable.bg_otp_box_inactive)
        }
        otpBoxes[0].requestFocus()
    }

    private fun setupVerifyButton() {
        btnVerify.setOnClickListener {
            if (isVerifying) return@setOnClickListener

            val otp = otpBoxes.joinToString("") { it.text.toString().trim() }

            if (otp.length != 4) {
                showError("Please enter the complete 4-digit OTP.")
                highlightBoxesError()
                return@setOnClickListener
            }

            if (sessionId.isBlank()) {
                showError("Verification session expired. Request a new OTP.")
                return@setOnClickListener
            }

            verifyWithTwoFactor(otp)
        }
    }

    private fun verifyWithTwoFactor(otp: String) {
        isVerifying = true
        btnVerify.isEnabled = false
        btnVerify.text = "Verifying..."
        hideError()

        TwoFactorOtpService.verifyOtp(
            sessionId = sessionId,
            otpCode = otp,
            onSuccess = {
                if (isFinishing || isDestroyed) return@verifyOtp
                onLoginSuccess(phoneNumber)
            },
            onError = { errorMessage ->
                if (isFinishing || isDestroyed) return@verifyOtp
                showError(errorMessage)
                highlightBoxesError()
                resetVerifyButton()
            }
        )
    }

    private fun onLoginSuccess(phone: String) {
        countDownTimer?.cancel()

        val nextActivity = intent.getStringExtra("NEXT_ACTIVITY")

        if (nextActivity == "ADMIN") {
            val db = MetroDatabaseHelper.getInstance(this)
            db.setAdminLoggedIn(true)
            db.setAdminSetting(MetroDatabaseHelper.KEY_ADMIN_MOBILE, phone)

            Toast.makeText(
                this,
                "Admin OTP verified! Welcome to Admin Console",
                Toast.LENGTH_SHORT
            ).show()

            startActivity(Intent(this, com.example.m1.admin.AdminActivity::class.java))
            finish()
            return
        }

        val db = MetroDatabaseHelper.getInstance(this)
        val userName = intent.getStringExtra("USER_NAME")
        val isRegistration = intent.getBooleanExtra("IS_REGISTRATION", false)

        if (isRegistration) {
            val inserted = db.registerNewUser(userName ?: "Metro Passenger", phone)
            if (!inserted) {
                showError("Mobile number is already registered. Please log in instead.")
                resetVerifyButton()
                return
            }
        } else {
            db.registerOrSyncUser(userName, phone)
        }

        TicketManager.setLoggedIn(this, phone)
        TicketManager.setOnboardingCompleted(this)

        Toast.makeText(
            this,
            "Phone number verified successfully!",
            Toast.LENGTH_SHORT
        ).show()

        val destination = if (nextActivity == "PAYMENT") {
            Intent(this, PaymentActivity::class.java).apply {
                putExtra("FROM_STATION", intent.getStringExtra("FROM_STATION"))
                putExtra("TO_STATION", intent.getStringExtra("TO_STATION"))
                putExtra("PASSENGERS", intent.getIntExtra("PASSENGERS", 1))
                putExtra("JOURNEY_TYPE", intent.getStringExtra("JOURNEY_TYPE"))
                putExtra("DATE", intent.getStringExtra("DATE"))
                putExtra("FARE", intent.getDoubleExtra("FARE", 25.0))
            }
        } else {
            Intent(this, MainActivity::class.java)
        }

        destination.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(destination)
        finish()
    }

    private fun resetVerifyButton() {
        isVerifying = false
        btnVerify.isEnabled = true
        btnVerify.text = "Verify & Proceed"
    }

    private fun showError(message: String) {
        tvOtpError.text = message
        tvOtpError.visibility = View.VISIBLE
    }

    private fun hideError() {
        tvOtpError.visibility = View.GONE
    }

    private fun highlightBoxesError() {
        otpBoxes.forEach {
            it.setBackgroundResource(R.drawable.bg_otp_box_error)
        }
    }

    override fun onDestroy() {
        countDownTimer?.cancel()
        super.onDestroy()
    }
}
