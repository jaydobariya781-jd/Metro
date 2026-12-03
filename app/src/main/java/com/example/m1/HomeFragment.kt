package com.example.m1

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.m1.admin.AdminActivity
import com.example.m1.admin.AdminLoginActivity
import com.example.m1.db.MetroDatabaseHelper

/**
 * HomeFragment
 * Encapsulates the home dashboard screen: top greeting, admin shortcut,
 * notification icon, 2x2 quick action feature cards, and dynamic recent ticket bookings.
 */
class HomeFragment : Fragment() {

    private lateinit var llRecentTicketsContainer: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        llRecentTicketsContainer = view.findViewById(R.id.ll_recent_tickets_container)

        setupListeners(view)
        bindUserHeader(view)
        loadRecentTickets()
    }

    override fun onResume() {
        super.onResume()
        view?.let { bindUserHeader(it) }
        loadRecentTickets()
    }

    private fun bindUserHeader(root: View) {
        val ctx = context ?: return
        val db = MetroDatabaseHelper.getInstance(ctx)
        val userName = db.getPassengerPref(MetroDatabaseHelper.PREF_USER_NAME, "Rahul Sharma")
        root.findViewById<TextView>(R.id.tv_username)?.text = "Hello, $userName"
        AvatarStorageHelper.loadPassengerAvatar(ctx, root.findViewById(R.id.iv_avatar))

        val unreadCount = db.getUnreadNotificationsCount("PASSENGER")
        root.findViewById<View>(R.id.view_home_notif_dot)?.visibility =
            if (unreadCount > 0) View.VISIBLE else View.GONE
    }

    private fun setupListeners(view: View) {
        val openBooking = {
            startActivity(Intent(requireContext(), BookTicketActivity::class.java))
        }

        // Admin Portal Icon -> require Admin Login if not already logged in
        view.findViewById<ImageView>(R.id.iv_admin_panel)?.setOnClickListener {
            val ctx = requireContext()
            val target = if (MetroDatabaseHelper.getInstance(ctx).isAdminLoggedIn()) {
                AdminActivity::class.java
            } else {
                AdminLoginActivity::class.java
            }
            startActivity(Intent(ctx, target))
        }

        // 2x2 Feature Grid
        view.findViewById<CardView>(R.id.card_book_ticket)?.setOnClickListener { openBooking() }

        view.findViewById<CardView>(R.id.card_my_tickets)?.setOnClickListener {
            (activity as? MainActivity)?.selectTab(1)
        }

        view.findViewById<CardView>(R.id.card_route_map)?.setOnClickListener {
            (activity as? MainActivity)?.selectTab(2)
        }

        view.findViewById<CardView>(R.id.card_profile_menu)?.setOnClickListener {
            (activity as? MainActivity)?.selectTab(3)
        }

        // Notification Icon
        val openNotifications = {
            startActivity(Intent(requireContext(), NotificationsActivity::class.java))
        }
        view.findViewById<ImageView>(R.id.iv_notification)?.setOnClickListener { openNotifications() }
        view.findViewById<View>(R.id.layout_notification_bell)?.setOnClickListener { openNotifications() }

        // User Avatar click switches to profile
        view.findViewById<ImageView>(R.id.iv_avatar)?.setOnClickListener {
            (activity as? MainActivity)?.selectTab(3)
        }

        // Recent Bookings - See All switches to Tickets tab
        view.findViewById<TextView>(R.id.tv_see_all)?.setOnClickListener {
            (activity as? MainActivity)?.selectTab(1)
        }
    }

    fun loadRecentTickets() {
        val context = context ?: return
        llRecentTicketsContainer.removeAllViews()
        val tickets = TicketManager.getAllTickets(context).take(2)
        val inflater = LayoutInflater.from(context)

        for (ticket in tickets) {
            val cardView = inflater.inflate(R.layout.item_ticket_card, llRecentTicketsContainer, false)

            cardView.findViewById<TextView>(R.id.tv_ticket_route).text =
                "${ticket.fromStation} → ${ticket.toStation}"

            val passLabel = if (ticket.passengers == 1) "1 Pass." else "${ticket.passengers} Pass."
            cardView.findViewById<TextView>(R.id.tv_ticket_datetime).text =
                "${ticket.date} • ${ticket.time} • $passLabel"

            cardView.findViewById<TextView>(R.id.tv_ticket_id).text =
                "ID: ${ticket.ticketId}"

            cardView.findViewById<TextView>(R.id.tv_ticket_fare).text =
                "₹${"%.2f".format(ticket.fare)}"

            val tvStatus = cardView.findViewById<TextView>(R.id.tv_ticket_status)
            tvStatus.text = ticket.status
            if (ticket.status.equals("EXPIRED", ignoreCase = true)) {
                tvStatus.background = ContextCompat.getDrawable(context, R.drawable.bg_badge_grey)
                tvStatus.setTextColor(android.graphics.Color.parseColor("#64748B"))
            } else {
                tvStatus.background = ContextCompat.getDrawable(context, R.drawable.bg_badge_green)
                tvStatus.setTextColor(android.graphics.Color.parseColor("#16A34A"))
            }

            cardView.setOnClickListener {
                val intent = Intent(requireContext(), BookingSuccessActivity::class.java).apply {
                    putExtra("TICKET_ID", ticket.ticketId)
                }
                startActivity(intent)
            }

            llRecentTicketsContainer.addView(cardView)
        }
        UserThemeHelper.applyTheme(context, view)
        UserLanguageHelper.applyLanguage(context, view)
    }
}
