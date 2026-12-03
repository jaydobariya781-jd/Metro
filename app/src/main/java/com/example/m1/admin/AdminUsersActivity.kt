package com.example.m1.admin

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import com.example.m1.AvatarStorageHelper
import com.example.m1.NotificationsActivity
import com.example.m1.MetroDialogHelper
import com.example.m1.R
import com.example.m1.ValidationUtils
import com.google.android.material.button.MaterialButton

/**
 * User Management Activity for Admin Panel
 * Allows full CRUD operations, live search filtering, pagination, and role management.
 */
class AdminUsersActivity : AppCompatActivity() {

    private lateinit var etSearchUsers: EditText
    private lateinit var btnFilterUsers: ImageView
    private lateinit var btnAddNewUser: MaterialButton
    private lateinit var llUsersContainer: LinearLayout

    // Pagination
    private lateinit var btnPagePrev: TextView
    private lateinit var btnPage1: TextView
    private lateinit var btnPage2: TextView
    private lateinit var btnPage3: TextView
    private lateinit var btnPageNext: TextView

    private var currentPage = 1
    private var currentQuery = ""
    private var currentFilter = "ALL"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_users)

        initViews()
        setupHeader()
        setupSearchAndFilter()
        setupAddUser()
        setupPagination()
        setupBottomNav()
        loadUsers()
    }

    override fun onResume() {
        super.onResume()
        AvatarStorageHelper.loadAdminAvatar(this, findViewById(R.id.iv_admin_profile))
        loadUsers()
    }

    private fun initViews() {
        etSearchUsers = findViewById(R.id.et_search_users)
        btnFilterUsers = findViewById(R.id.btn_filter_users)
        btnAddNewUser = findViewById(R.id.btn_add_new_user)
        llUsersContainer = findViewById(R.id.ll_users_container)

        btnPagePrev = findViewById(R.id.btn_page_prev)
        btnPage1 = findViewById(R.id.btn_page_1)
        btnPage2 = findViewById(R.id.btn_page_2)
        btnPage3 = findViewById(R.id.btn_page_3)
        btnPageNext = findViewById(R.id.btn_page_next)
    }

    private fun setupHeader() {
        findViewById<TextView>(R.id.tv_admin_brand)?.setOnClickListener {
            finish()
        }

        findViewById<ImageView>(R.id.iv_admin_bell)?.setOnClickListener {
            val intent = Intent(this, NotificationsActivity::class.java).apply {
                putExtra(NotificationsActivity.EXTRA_AUDIENCE, "ADMIN")
            }
            startActivity(intent)
        }

        findViewById<ImageView>(R.id.iv_admin_profile)?.setOnClickListener {
            Toast.makeText(this, "Admin Session: Full Access Granted", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupSearchAndFilter() {
        etSearchUsers.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
                currentQuery = s?.toString()?.trim() ?: ""
                currentPage = 1
                loadUsers()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnFilterUsers.setOnClickListener {
            val filterOptions = arrayOf("All Users", "Active Only", "Unactive Only", "Admins Only", "Standard Users")
            val filterValues = arrayOf("ALL", "ACTIVE", "UNACTIVE", "ADMIN", "USER")
            val selectedIdx = filterValues.indexOf(currentFilter).coerceAtLeast(0)
            MetroDialogHelper.showSingleChoice(
                context = this,
                title = "Filter Application Users",
                options = filterOptions,
                selectedIndex = selectedIdx,
                iconRes = R.drawable.ic_person_account
            ) { which ->
                currentFilter = filterValues[which]
                currentPage = 1
                Toast.makeText(this, "Filtering: ${filterOptions[which]}", Toast.LENGTH_SHORT).show()
                loadUsers()
            }
        }
    }

    private fun setupAddUser() {
        btnAddNewUser.setOnClickListener {
            showUserDialog(null)
        }
    }

    private fun setupPagination() {
        btnPage1.setOnClickListener {
            currentPage = 1
            loadUsers()
        }
        btnPage2.setOnClickListener {
            currentPage = 2
            loadUsers()
        }
        btnPage3.setOnClickListener {
            currentPage = 3
            loadUsers()
        }

        btnPagePrev.setOnClickListener {
            if (currentPage > 1) {
                currentPage--
                loadUsers()
            } else {
                Toast.makeText(this, "Already on first page", Toast.LENGTH_SHORT).show()
            }
        }

        btnPageNext.setOnClickListener {
            val totalPages = UserManager.getTotalPages(3, currentQuery, currentFilter)
            if (currentPage < totalPages) {
                currentPage++
                loadUsers()
            } else {
                Toast.makeText(this, "Already on last page", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updatePaginationUI() {
        val totalPages = UserManager.getTotalPages(3, currentQuery, currentFilter)

        val pageButtons = listOf(btnPage1, btnPage2, btnPage3)
        for (i in pageButtons.indices) {
            val pageNum = i + 1
            val btn = pageButtons[i]

            if (pageNum <= totalPages) {
                btn.visibility = View.VISIBLE
                if (pageNum == currentPage) {
                    btn.background = ContextCompat.getDrawable(this, R.drawable.bg_page_active_blue)
                    btn.backgroundTintList = null
                    btn.setTextColor(Color.WHITE)
                } else {
                    btn.background = ContextCompat.getDrawable(this, R.drawable.bg_page_inactive_white)
                    val isDark = AdminThemeHelper.isDarkModeEnabled(this)
                    btn.backgroundTintList = if (isDark) {
                        android.content.res.ColorStateList.valueOf(Color.parseColor("#273449"))
                    } else null
                    btn.setTextColor(Color.parseColor(if (isDark) "#94A3B8" else "#334155"))
                }
            } else {
                btn.visibility = View.GONE
            }
        }
    }

    private fun loadUsers() {
        llUsersContainer.removeAllViews()
        val users = UserManager.getUsers(currentPage, 3, currentQuery, currentFilter)
        val inflater = LayoutInflater.from(this)

        if (users.isEmpty()) {
            val emptyTv = TextView(this).apply {
                text = "No users found matching '$currentQuery'"
                textSize = 14f
                setTextColor(Color.parseColor("#64748B"))
                setPadding(20, 40, 20, 40)
                gravity = android.view.Gravity.CENTER
            }
            llUsersContainer.addView(emptyTv)
        } else {
            for (user in users) {
                val cardView = inflater.inflate(R.layout.item_admin_user_card, llUsersContainer, false)

                cardView.findViewById<TextView>(R.id.tv_user_name).text = user.name
                cardView.findViewById<TextView>(R.id.tv_user_email).text = user.email

                // Role badge
                val tvRole = cardView.findViewById<TextView>(R.id.tv_user_role_badge)
                tvRole.text = user.role.uppercase()
                if (user.role.equals("ADMIN", ignoreCase = true)) {
                    tvRole.background = ContextCompat.getDrawable(this, R.drawable.bg_role_admin_pill)
                    tvRole.setTextColor(Color.parseColor("#1D4ED8"))
                } else {
                    tvRole.background = ContextCompat.getDrawable(this, R.drawable.bg_role_user_pill)
                    tvRole.setTextColor(Color.parseColor("#7C3AED"))
                }

                // Status dot & label
                val viewDot = cardView.findViewById<View>(R.id.view_status_dot)
                val tvStatus = cardView.findViewById<TextView>(R.id.tv_user_status_label)
                tvStatus.text = user.status

                if (user.status.equals("Active", ignoreCase = true)) {
                    viewDot.backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#16A34A"))
                    tvStatus.setTextColor(Color.parseColor("#0F172A"))
                } else {
                    viewDot.backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#EF4444"))
                    tvStatus.setTextColor(Color.parseColor("#EF4444"))
                }

                // Edit Button Click
                cardView.findViewById<ImageView>(R.id.btn_edit_user).setOnClickListener {
                    showUserDialog(user)
                }

                // Delete Button Click
                cardView.findViewById<ImageView>(R.id.btn_delete_user).setOnClickListener {
                    showDeleteConfirmDialog(user)
                }

                // Card Click: Profile details
                cardView.setOnClickListener {
                    Toast.makeText(this, "${user.name} • ${user.role} • ${user.status}", Toast.LENGTH_SHORT).show()
                }

                llUsersContainer.addView(cardView)
            }
        }

        updatePaginationUI()
        AdminThemeHelper.applyTheme(this)
    }

    private fun showUserDialog(existingUser: UserModel?) {
        val isEdit = existingUser != null
        val title = if (isEdit) "Edit User Profile" else "Add New Metro User"

        val layout = MetroDialogHelper.createFormContainer(this)
        val etName = MetroDialogHelper.createInput(this, "Full Name", existingUser?.name ?: "")
        val etEmail = MetroDialogHelper.createInput(
            this,
            "Email Address",
            existingUser?.email ?: "",
            android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        )

        val roleIdx = if (existingUser?.role.equals("ADMIN", ignoreCase = true)) 1 else 0
        val (rgRole, roleButtons) = MetroDialogHelper.createRadioGroupRow(this, listOf("USER", "ADMIN"), roleIdx)
        val rbAdmin = roleButtons[1]

        val statusIdx = if (existingUser?.status.equals("Unactive", ignoreCase = true)) 1 else 0
        val (rgStatus, statusButtons) = MetroDialogHelper.createRadioGroupRow(this, listOf("Active", "Unactive"), statusIdx)
        val rbActive = statusButtons[0]

        layout.addView(MetroDialogHelper.createLabel(this, "Full Name", topMarginDp = 4))
        layout.addView(etName)
        layout.addView(MetroDialogHelper.createLabel(this, "Email Address", topMarginDp = 4))
        layout.addView(etEmail)
        layout.addView(MetroDialogHelper.createLabel(this, "Select Role", topMarginDp = 8))
        layout.addView(rgRole)
        layout.addView(MetroDialogHelper.createLabel(this, "Select Status", topMarginDp = 8))
        layout.addView(rgStatus)

        MetroDialogHelper.showCustomForm(
            context = this,
            title = title,
            contentView = layout,
            positiveText = if (isEdit) "Save Changes" else "Add User",
            negativeText = "Cancel",
            iconRes = R.drawable.ic_person_account,
            onValidatePositive = { dialog ->
                val name = etName.text.toString().trim()
                val email = etEmail.text.toString().trim()
                val role = if (rbAdmin.isChecked) "ADMIN" else "USER"
                val status = if (rbActive.isChecked) "Active" else "Unactive"

                if (!ValidationUtils.isValidPersonName(name)) {
                    etName.error = "Please enter a valid full name (at least 2 letters)"
                    etName.requestFocus()
                    return@showCustomForm
                }

                if (email.isEmpty()) {
                    etEmail.error = "Please enter email address"
                    etEmail.requestFocus()
                    return@showCustomForm
                }

                if (!ValidationUtils.isValidEmail(email)) {
                    etEmail.error = "Please enter a valid email address (e.g. name@metro.com)"
                    etEmail.requestFocus()
                    return@showCustomForm
                }

                if (isEdit && existingUser != null) {
                    UserManager.updateUser(existingUser.id, name, email, role, status)
                    Toast.makeText(this, "User '$name' updated successfully!", Toast.LENGTH_SHORT).show()
                } else {
                    val newUser = UserModel(
                        id = "U-${System.currentTimeMillis() % 10000}",
                        name = name,
                        email = email,
                        role = role,
                        status = status
                    )
                    UserManager.addUser(newUser)
                    Toast.makeText(this, "User '$name' added successfully!", Toast.LENGTH_SHORT).show()
                }
                dialog.dismiss()
                loadUsers()
            }
        )
    }

    private fun showDeleteConfirmDialog(user: UserModel) {
        MetroDialogHelper.showMessage(
            context = this,
            title = "Delete User",
            message = "Are you sure you want to delete ${user.name} (${user.email})? This action cannot be undone.",
            positiveText = "Delete",
            negativeText = "Cancel",
            tone = MetroDialogHelper.Tone.DANGER,
            iconRes = R.drawable.ic_trash_delete,
            onPositive = {
                UserManager.deleteUser(user.id)
                Toast.makeText(this, "User ${user.name} deleted", Toast.LENGTH_SHORT).show()
                loadUsers()
            }
        )
    }

    private fun setupBottomNav() {
        // Tab 1: Home -> open AdminActivity
        findViewById<LinearLayout>(R.id.nav_admin_home)?.setOnClickListener {
            val intent = Intent(this, AdminActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            }
            startActivity(intent)
            finish()
        }

        // Tab 2: Users -> already here
        findViewById<LinearLayout>(R.id.nav_admin_users)?.setOnClickListener {
            // Already here
        }

        // Tab 3: Settings
        findViewById<LinearLayout>(R.id.nav_admin_settings)?.setOnClickListener {
            val intent = Intent(this, AdminSettingsActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            }
            startActivity(intent)
            finish()
        }
    }
}
