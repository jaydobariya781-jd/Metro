package com.example.m1

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.m1.db.MetroDatabaseHelper

/**
 * Register Activity
 * Handles new user sign-up with real-time input validation, custom error styling,
 * 10-digit mobile number checks, Terms & Privacy modal, and 2Factor.in 4-digit OTP dispatch.
 */
class RegisterActivity : AppCompatActivity() {

    private lateinit var ivBack: ImageView
    private lateinit var etFullName: EditText
    private lateinit var tvNameError: TextView
    private lateinit var etMobile: EditText
    private lateinit var tvMobileError: TextView
    private lateinit var btnRegister: Button
    private lateinit var tvTerms: TextView
    private lateinit var tvLoginLink: TextView

    private var defaultRegisterButtonText: CharSequence = "Register"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        initViews()
        applyPrefillMobile()
        setupListeners()
        setupRealtimeValidation()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyPrefillMobile()
    }

    private fun applyPrefillMobile() {
        val rawPrefill = intent.getStringExtra("PREFILL_MOBILE")
            ?: intent.getStringExtra("PHONE_NUMBER")
            ?: return
        val digits10 = ValidationUtils.extractIndianMobile10(rawPrefill).take(10)
        if (digits10.isNotEmpty()) {
            etMobile.setText(digits10)
            etMobile.setSelection(digits10.length)
            clearMobileError()
            etFullName.requestFocus()
        }
    }

    private fun initViews() {
        ivBack = findViewById(R.id.iv_back)
        etFullName = findViewById(R.id.et_full_name)
        tvNameError = findViewById(R.id.tv_name_error)
        etMobile = findViewById(R.id.et_mobile)
        tvMobileError = findViewById(R.id.tv_mobile_error)
        btnRegister = findViewById(R.id.btn_register)
        defaultRegisterButtonText = btnRegister.text
        tvTerms = findViewById(R.id.tv_terms)
        tvLoginLink = findViewById(R.id.tv_login_link)
    }

    private fun setupListeners() {
        ivBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        tvLoginLink.setOnClickListener {
            finish()
        }

        tvTerms.setOnClickListener {
            MetroDialogHelper.showMessage(
                context = this,
                title = "Terms of Service & Privacy",
                message = "Welcome to Ahmedabad Metro!\n\n" +
                    "• Your registered mobile number is used strictly for ticketing, OTP verification, and journey updates.\n\n" +
                    "• One account is valid across all metro corridors, including North-South and East-West lines.\n\n" +
                    "• We never share your personal transit information or payment credentials with third parties.",
                positiveText = "I Understand",
                iconRes = R.drawable.ic_terms_doc
            )
        }

        btnRegister.setOnClickListener {
            if (validateForm()) {
                val name = etFullName.text.toString().trim()
                val rawPhone = etMobile.text.toString().trim()
                val cleanPhone = ValidationUtils.extractIndianMobile10(rawPhone)
                val e164Phone = "+91$cleanPhone"

                if (MetroDatabaseHelper.getInstance(this).isMobileRegistered(e164Phone)) {
                    showMobileError("This mobile number is already registered. Please log in instead.")
                    Toast.makeText(
                        this,
                        "Account already exists for $e164Phone. Please Log In.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@setOnClickListener
                }

                sendRegistrationOtp(e164Phone, name)
            }
        }
    }

    private fun sendRegistrationOtp(phoneNumber: String, fullName: String) {
        btnRegister.isEnabled = false
        btnRegister.text = "Sending OTP..."
        clearMobileError()

        TwoFactorOtpService.sendOtp(
            phoneNumber = phoneNumber,
            onSuccess = { sessionId ->
                if (isFinishing || isDestroyed) return@sendOtp
                btnRegister.isEnabled = true
                btnRegister.text = defaultRegisterButtonText
                Toast.makeText(this, "4-digit OTP sent to $phoneNumber", Toast.LENGTH_SHORT).show()

                val intent = Intent(this, VerifyOtpActivity::class.java).apply {
                    putExtra("PHONE_NUMBER", phoneNumber)
                    putExtra("SESSION_ID", sessionId)
                    putExtra("USER_NAME", fullName)
                    putExtra("IS_REGISTRATION", true)
                }
                startActivity(intent)
            },
            onError = { errorMessage ->
                if (isFinishing || isDestroyed) return@sendOtp
                btnRegister.isEnabled = true
                btnRegister.text = defaultRegisterButtonText
                showMobileError(errorMessage)
                Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
            }
        )
    }

    private fun setupRealtimeValidation() {
        etFullName.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (tvNameError.visibility == View.VISIBLE) {
                    clearNameError()
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        etFullName.setOnFocusChangeListener { _, hasFocus ->
            if (tvNameError.visibility != View.VISIBLE) {
                etFullName.setBackgroundResource(
                    if (hasFocus) R.drawable.bg_input_box_active else R.drawable.bg_input_box
                )
            }
        }

        etMobile.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (tvMobileError.visibility == View.VISIBLE) {
                    clearMobileError()
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        etMobile.setOnFocusChangeListener { _, hasFocus ->
            if (tvMobileError.visibility != View.VISIBLE) {
                etMobile.setBackgroundResource(
                    if (hasFocus) R.drawable.bg_input_box_active else R.drawable.bg_input_box
                )
            }
        }
    }

    private fun validateForm(): Boolean {
        var isValid = true
        var firstErrorField: EditText? = null

        val name = etFullName.text.toString().trim()
        val rawPhone = etMobile.text.toString().trim()
        val cleanPhone = ValidationUtils.extractIndianMobile10(rawPhone)

        when {
            name.isEmpty() -> {
                showNameError("Please enter your full name")
                isValid = false
                firstErrorField = firstErrorField ?: etFullName
            }
            name.length < 3 -> {
                showNameError("Full name must be at least 3 characters")
                isValid = false
                firstErrorField = firstErrorField ?: etFullName
            }
            !ValidationUtils.isValidPersonName(name) -> {
                showNameError("Full name must contain only alphabets")
                isValid = false
                firstErrorField = firstErrorField ?: etFullName
            }
            else -> clearNameError()
        }

        when {
            cleanPhone.isEmpty() -> {
                showMobileError("Please enter your mobile number")
                isValid = false
                firstErrorField = firstErrorField ?: etMobile
            }
            cleanPhone.length != 10 -> {
                showMobileError("Mobile number must be exactly 10 digits")
                isValid = false
                firstErrorField = firstErrorField ?: etMobile
            }
            !ValidationUtils.isValidIndianMobile(cleanPhone) -> {
                showMobileError("Enter a valid Indian mobile number starting with 6, 7, 8, or 9")
                isValid = false
                firstErrorField = firstErrorField ?: etMobile
            }
            else -> clearMobileError()
        }

        firstErrorField?.requestFocus()
        return isValid
    }

    private fun showNameError(errorMessage: String) {
        tvNameError.text = errorMessage
        tvNameError.visibility = View.VISIBLE
        etFullName.setBackgroundResource(R.drawable.bg_input_box_error)
        shakeView(tvNameError)
    }

    private fun clearNameError() {
        tvNameError.visibility = View.GONE
        etFullName.setBackgroundResource(
            if (etFullName.hasFocus()) R.drawable.bg_input_box_active else R.drawable.bg_input_box
        )
    }

    private fun showMobileError(errorMessage: String) {
        tvMobileError.text = errorMessage
        tvMobileError.visibility = View.VISIBLE
        etMobile.setBackgroundResource(R.drawable.bg_input_box_error)
        shakeView(tvMobileError)
    }

    private fun clearMobileError() {
        tvMobileError.visibility = View.GONE
        etMobile.setBackgroundResource(
            if (etMobile.hasFocus()) R.drawable.bg_input_box_active else R.drawable.bg_input_box
        )
    }

    private fun shakeView(view: View) {
        view.animate().translationXBy(8f).setDuration(40).withEndAction {
            view.animate().translationXBy(-16f).setDuration(40).withEndAction {
                view.animate().translationXBy(8f).setDuration(40).start()
            }.start()
        }.start()
    }
}
