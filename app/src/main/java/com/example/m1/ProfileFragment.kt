package com.example.m1

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.m1.admin.AdminActivity
import com.example.m1.admin.AdminLoginActivity
import com.example.m1.db.MetroDatabaseHelper

/**
 * ProfileFragment
 * Displays user commuter details, profile photo picker (camera & gallery),
 * trip history shortcuts, saved stations, Daily Pass activation, settings,
 * help & support, and admin console access.
 */
class ProfileFragment : Fragment() {

    private var pendingCameraUri: Uri? = null

    private val takePhotoLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val ctx = context ?: return@registerForActivityResult
        val uri = pendingCameraUri
        if (success && uri != null && AvatarStorageHelper.savePassengerAvatarFromUri(ctx, uri)) {
            view?.findViewById<ImageView>(R.id.iv_profile_photo)?.let {
                AvatarStorageHelper.loadPassengerAvatar(ctx, it)
            }
            Toast.makeText(ctx, "Profile photo updated!", Toast.LENGTH_SHORT).show()
        }
    }

    private val pickGalleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        val ctx = context ?: return@registerForActivityResult
        if (uri != null && AvatarStorageHelper.savePassengerAvatarFromUri(ctx, uri)) {
            view?.findViewById<ImageView>(R.id.iv_profile_photo)?.let {
                AvatarStorageHelper.loadPassengerAvatar(ctx, it)
            }
            Toast.makeText(ctx, "Profile photo updated!", Toast.LENGTH_SHORT).show()
        } else if (uri != null) {
            Toast.makeText(ctx, "Could not load selected image", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        bindProfileData(view)
        setupAvatarPicker(view)
        setupMenuActions(view)
        context?.let {
            UserThemeHelper.applyTheme(it, view)
            UserLanguageHelper.applyLanguage(it, view)
        }
    }

    override fun onResume() {
        super.onResume()
        view?.let { root ->
            bindProfileData(root)
            context?.let {
                UserThemeHelper.applyTheme(it, root)
                UserLanguageHelper.applyLanguage(it, root)
            }
        }
    }

    private fun bindProfileData(root: View) {
        val ctx = context ?: return
        val db = MetroDatabaseHelper.getInstance(ctx)
        val userName = db.getPassengerPref(MetroDatabaseHelper.PREF_USER_NAME, "Rahul Sharma")
        val userPhone = TicketManager.getUserPhone(ctx)
        root.findViewById<TextView>(R.id.tv_profile_name)?.text = userName
        root.findViewById<TextView>(R.id.tv_profile_phone)?.text = userPhone
        AvatarStorageHelper.loadPassengerAvatar(ctx, root.findViewById(R.id.iv_profile_photo))
    }

    private fun setupAvatarPicker(root: View) {
        val openPicker = {
            val ctx = context
            if (ctx != null) {
                val options = arrayOf("Take Photo", "Select Photo from Gallery", "Reset to Default Photo")
                MetroDialogHelper.showOptions(
                    context = ctx,
                    title = "Change Profile Photo",
                    options = options,
                    iconRes = R.drawable.ic_person_account
                ) { which ->
                    when (which) {
                        0 -> {
                            val uri = AvatarStorageHelper.createTempCameraUri(ctx, "passenger")
                            pendingCameraUri = uri
                            takePhotoLauncher.launch(uri)
                        }
                        1 -> pickGalleryLauncher.launch("image/*")
                        2 -> {
                            AvatarStorageHelper.resetPassengerAvatar(ctx)
                            AvatarStorageHelper.loadPassengerAvatar(
                                ctx,
                                root.findViewById(R.id.iv_profile_photo)
                            )
                            Toast.makeText(ctx, "Profile photo reset to default", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }

        root.findViewById<FrameLayout>(R.id.fl_profile_avatar)?.setOnClickListener { openPicker() }
        root.findViewById<ImageView>(R.id.iv_profile_photo)?.setOnClickListener { openPicker() }
    }

    private fun setupMenuActions(view: View) {
        view.findViewById<ImageView>(R.id.btn_edit_profile)?.setOnClickListener {
            startActivity(Intent(requireContext(), SettingsActivity::class.java))
        }

        view.findViewById<LinearLayout>(R.id.row_my_tickets)?.setOnClickListener {
            (activity as? MainActivity)?.selectTab(1, isHistory = false)
        }

        view.findViewById<LinearLayout>(R.id.row_trip_history)?.setOnClickListener {
            (activity as? MainActivity)?.selectTab(1, isHistory = true)
        }

        view.findViewById<LinearLayout>(R.id.row_saved_stations)?.setOnClickListener {
            startActivity(Intent(requireContext(), SavedStationsActivity::class.java))
        }

        view.findViewById<LinearLayout>(R.id.row_payment_methods)?.setOnClickListener {
            startActivity(Intent(requireContext(), DailyPassOtpActivity::class.java))
        }

        view.findViewById<LinearLayout>(R.id.row_settings)?.setOnClickListener {
            startActivity(Intent(requireContext(), SettingsActivity::class.java))
        }

        view.findViewById<LinearLayout>(R.id.row_help)?.setOnClickListener {
            startActivity(Intent(requireContext(), HelpSupportActivity::class.java))
        }

        view.findViewById<LinearLayout>(R.id.row_admin_panel)?.setOnClickListener {
            val ctx = requireContext()
            val target = if (MetroDatabaseHelper.getInstance(ctx).isAdminLoggedIn()) {
                AdminActivity::class.java
            } else {
                AdminLoginActivity::class.java
            }
            startActivity(Intent(ctx, target))
        }

        view.findViewById<Button>(R.id.btn_logout)?.setOnClickListener {
            TicketManager.logout(requireContext())
            Toast.makeText(requireContext(), "Logged out successfully", Toast.LENGTH_SHORT).show()
            val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            activity?.finish()
        }
    }
}
