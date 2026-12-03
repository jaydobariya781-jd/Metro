package com.example.m1.db

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.m1.TicketModel
import com.example.m1.ValidationUtils
import com.example.m1.admin.StationManager
import com.example.m1.admin.StationModel
import com.example.m1.admin.UserModel

data class SavedStationItem(
    val id: String,
    var stationName: String,
    var tag: String,
    var category: String, // "FAVORITE", "RECENT", "CUSTOM"
    var subtitle: String = ""
)

data class NotificationModel(
    val id: String,
    val title: String,
    val subtitle: String,
    val message: String,
    val category: String,     // "ALERT", "OFFER", "TICKET", "ADMIN"
    val audience: String,     // "PASSENGER", "ADMIN", "ALL"
    val isRead: Boolean,
    val timeLabel: String,
    val actionTarget: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Local SQLite database helper for the Ahmedabad Metro app.
 * Persists metro stations, admin users, passenger tickets, saved stations,
 * passenger preferences/profile, and admin settings.
 */
class MetroDatabaseHelper private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "ahmedabad_metro.db"
        const val DATABASE_VERSION = 6

        // Tables
        const val TABLE_STATIONS = "stations"
        const val TABLE_USERS = "users"
        const val TABLE_TICKETS = "tickets"
        const val TABLE_ADMIN_SETTINGS = "admin_settings"
        const val TABLE_SAVED_STATIONS = "saved_stations"
        const val TABLE_PASSENGER_PREFS = "passenger_prefs"
        const val TABLE_NOTIFICATIONS = "notifications"

        // Stations columns
        const val COL_ST_ID = "id"
        const val COL_ST_NAME = "name"
        const val COL_ST_CODE = "code"
        const val COL_ST_LINE = "line"
        const val COL_ST_TYPE = "type"
        const val COL_ST_IS_ACTIVE = "is_active"
        const val COL_ST_ADDRESS = "address"
        const val COL_ST_LATITUDE = "latitude"
        const val COL_ST_LONGITUDE = "longitude"
        const val COL_ST_HAS_PARKING = "has_parking"
        const val COL_ST_HAS_LIFT = "has_lift"
        const val COL_ST_HAS_ESCALATOR = "has_escalator"
        const val COL_ST_HAS_RESTROOM = "has_restroom"
        const val COL_ST_HAS_TICKET_COUNTER = "has_ticket_counter"
        const val COL_ST_SORT_ORDER = "sort_order"

        // Users columns
        const val COL_U_ID = "id"
        const val COL_U_NAME = "name"
        const val COL_U_EMAIL = "email"
        const val COL_U_MOBILE = "mobile_number"
        const val COL_U_ROLE = "role"
        const val COL_U_STATUS = "status"
        const val COL_U_SORT_ORDER = "sort_order"

        // Tickets columns
        const val COL_T_ID = "ticket_id"
        const val COL_T_FROM = "from_station"
        const val COL_T_TO = "to_station"
        const val COL_T_PASSENGERS = "passengers"
        const val COL_T_TYPE = "ticket_type"
        const val COL_T_DATE = "date"
        const val COL_T_TIME = "time"
        const val COL_T_FARE = "fare"
        const val COL_T_STATUS = "status"
        const val COL_T_PAYMENT_METHOD = "payment_method"
        const val COL_T_QR_DATA = "qr_data"
        const val COL_T_CREATED_AT = "created_at"

        // Admin settings columns
        const val COL_SET_KEY = "setting_key"
        const val COL_SET_VALUE = "setting_value"

        const val KEY_ADMIN_NAME = "admin_name"
        const val KEY_ADMIN_MOBILE = "admin_mobile"
        const val KEY_SMS_NOTIFICATIONS = "sms_notifications"
        const val KEY_DARK_MODE = "dark_mode"
        const val KEY_ADMIN_EMAIL = "admin_email"
        const val KEY_ADMIN_PASSWORD = "admin_password"
        const val KEY_ADMIN_LOGGED_IN = "admin_logged_in"

        // Saved stations columns
        const val COL_SAVED_ID = "id"
        const val COL_SAVED_NAME = "station_name"
        const val COL_SAVED_TAG = "tag"
        const val COL_SAVED_CATEGORY = "category"
        const val COL_SAVED_SUBTITLE = "subtitle"
        const val COL_SAVED_SORT_ORDER = "sort_order"

        // Passenger preferences columns
        const val COL_PREF_KEY = "pref_key"
        const val COL_PREF_VALUE = "pref_value"

        const val PREF_USER_NAME = "user_name"
        const val PREF_USER_PHONE = "user_phone"
        const val PREF_PUSH_NOTIFICATIONS = "push_notifications"
        const val PREF_SMS_ALERTS = "sms_alerts"
        const val PREF_LOCATION_MODE = "location_mode"
        const val PREF_LANGUAGE = "app_language"
        const val PREF_DARK_THEME = "dark_theme"

        // Notifications columns
        const val COL_N_ID = "id"
        const val COL_N_TITLE = "title"
        const val COL_N_SUBTITLE = "subtitle"
        const val COL_N_MESSAGE = "message"
        const val COL_N_CATEGORY = "category"
        const val COL_N_AUDIENCE = "audience"
        const val COL_N_IS_READ = "is_read"
        const val COL_N_TIME_LABEL = "time_label"
        const val COL_N_ACTION_TARGET = "action_target"
        const val COL_N_CREATED_AT = "created_at"

        @Volatile
        private var instance: MetroDatabaseHelper? = null

        fun getInstance(context: Context): MetroDatabaseHelper {
            return instance ?: synchronized(this) {
                instance ?: MetroDatabaseHelper(context).also { instance = it }
            }
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        createCoreTables(db)
        createV2Tables(db)
        createV5Tables(db)

        db.beginTransaction()
        try {
            seedStations(db)
            seedUsers(db)
            seedTickets(db)
            seedAdminSettings(db)
            seedSavedStations(db)
            seedPassengerPrefs(db)
            seedNotifications(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createV2Tables(db)
            db.beginTransaction()
            try {
                seedSavedStationsIfEmpty(db)
                seedPassengerPrefsIfEmpty(db)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        if (oldVersion < 3) {
            db.beginTransaction()
            try {
                backfillStationCoordinates(db)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        if (oldVersion < 4) {
            db.beginTransaction()
            try {
                seedAdminAuthDefaults(db)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        if (oldVersion < 5) {
            createV5Tables(db)
            db.beginTransaction()
            try {
                seedNotificationsIfEmpty(db)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        if (oldVersion < 6) {
            migrateUsersMobileColumnV6(db)
        }
    }

    private fun createCoreTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_STATIONS (
                $COL_ST_ID TEXT PRIMARY KEY,
                $COL_ST_NAME TEXT NOT NULL,
                $COL_ST_CODE TEXT NOT NULL,
                $COL_ST_LINE TEXT NOT NULL,
                $COL_ST_TYPE TEXT NOT NULL,
                $COL_ST_IS_ACTIVE INTEGER NOT NULL DEFAULT 1,
                $COL_ST_ADDRESS TEXT NOT NULL DEFAULT '',
                $COL_ST_LATITUDE TEXT NOT NULL DEFAULT '',
                $COL_ST_LONGITUDE TEXT NOT NULL DEFAULT '',
                $COL_ST_HAS_PARKING INTEGER NOT NULL DEFAULT 1,
                $COL_ST_HAS_LIFT INTEGER NOT NULL DEFAULT 1,
                $COL_ST_HAS_ESCALATOR INTEGER NOT NULL DEFAULT 0,
                $COL_ST_HAS_RESTROOM INTEGER NOT NULL DEFAULT 0,
                $COL_ST_HAS_TICKET_COUNTER INTEGER NOT NULL DEFAULT 1,
                $COL_ST_SORT_ORDER INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_USERS (
                $COL_U_ID TEXT PRIMARY KEY,
                $COL_U_NAME TEXT NOT NULL,
                $COL_U_EMAIL TEXT NOT NULL,
                $COL_U_MOBILE TEXT UNIQUE,
                $COL_U_ROLE TEXT NOT NULL,
                $COL_U_STATUS TEXT NOT NULL,
                $COL_U_SORT_ORDER INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_users_mobile_unique ON $TABLE_USERS($COL_U_MOBILE)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_TICKETS (
                $COL_T_ID TEXT PRIMARY KEY,
                $COL_T_FROM TEXT NOT NULL,
                $COL_T_TO TEXT NOT NULL,
                $COL_T_PASSENGERS INTEGER NOT NULL,
                $COL_T_TYPE TEXT NOT NULL,
                $COL_T_DATE TEXT NOT NULL,
                $COL_T_TIME TEXT NOT NULL,
                $COL_T_FARE REAL NOT NULL,
                $COL_T_STATUS TEXT NOT NULL,
                $COL_T_PAYMENT_METHOD TEXT NOT NULL,
                $COL_T_QR_DATA TEXT NOT NULL,
                $COL_T_CREATED_AT INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_ADMIN_SETTINGS (
                $COL_SET_KEY TEXT PRIMARY KEY,
                $COL_SET_VALUE TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    private fun createV2Tables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_SAVED_STATIONS (
                $COL_SAVED_ID TEXT PRIMARY KEY,
                $COL_SAVED_NAME TEXT NOT NULL,
                $COL_SAVED_TAG TEXT NOT NULL,
                $COL_SAVED_CATEGORY TEXT NOT NULL,
                $COL_SAVED_SUBTITLE TEXT NOT NULL DEFAULT '',
                $COL_SAVED_SORT_ORDER INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_PASSENGER_PREFS (
                $COL_PREF_KEY TEXT PRIMARY KEY,
                $COL_PREF_VALUE TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    private fun createV5Tables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_NOTIFICATIONS (
                $COL_N_ID TEXT PRIMARY KEY,
                $COL_N_TITLE TEXT NOT NULL,
                $COL_N_SUBTITLE TEXT NOT NULL,
                $COL_N_MESSAGE TEXT NOT NULL,
                $COL_N_CATEGORY TEXT NOT NULL,
                $COL_N_AUDIENCE TEXT NOT NULL,
                $COL_N_IS_READ INTEGER NOT NULL DEFAULT 0,
                $COL_N_TIME_LABEL TEXT NOT NULL,
                $COL_N_ACTION_TARGET TEXT NOT NULL DEFAULT '',
                $COL_N_CREATED_AT INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    // ==================== SEED DATA ====================

    private fun defaultStationsList(): List<StationModel> = listOf(
        StationModel("ST-01", "Sabarmati", "SBM", StationManager.LINE_BLUE, "Underground", true, latitude = "23.0916", longitude = "72.5897"),
        StationModel("ST-02", "Acharya Atre Chowk", "AAC", StationManager.LINE_RED, "Elevated", true, latitude = "23.0588", longitude = "72.5732"),
        StationModel("ST-03", "Motera Stadium", "MOT", StationManager.LINE_BLUE, "At-grade", false, latitude = "23.0917", longitude = "72.5975"),
        StationModel("ST-04", "Gandhinagar Capital", "GNC", StationManager.LINE_BLUE, "Underground", true, latitude = "23.2215", longitude = "72.6369"),
        StationModel("ST-05", "Thaltej Gam", "THG", StationManager.LINE_BLUE, "Elevated", true, latitude = "23.0504", longitude = "72.5011"),
        StationModel("ST-06", "Thaltej", "THL", StationManager.LINE_BLUE, "Elevated", true, latitude = "23.0497", longitude = "72.5174"),
        StationModel("ST-07", "Doordarshan Kendra", "DDK", StationManager.LINE_BLUE, "Elevated", true, latitude = "23.0468", longitude = "72.5290"),
        StationModel("ST-08", "Gurukul Road", "GKR", StationManager.LINE_BLUE, "Elevated", true, latitude = "23.0442", longitude = "72.5391"),
        StationModel("ST-09", "Gujarat University", "GJU", StationManager.LINE_BLUE, "Elevated", true, latitude = "23.0389", longitude = "72.5484"),
        StationModel("ST-10", "Commerce Six Road", "CSR", StationManager.LINE_BLUE, "Elevated", true, latitude = "23.0372", longitude = "72.5567"),
        StationModel("ST-11", "SP Stadium", "SPS", StationManager.LINE_BLUE, "Elevated", true, latitude = "23.0381", longitude = "72.5642"),
        StationModel("ST-12", "Old High Court", "OHC", StationManager.LINE_BLUE, "Elevated", true, latitude = "23.0361", longitude = "72.5715"),
        StationModel("ST-13", "Shahpur", "SHP", StationManager.LINE_BLUE, "Underground", true, latitude = "23.0342", longitude = "72.5818"),
        StationModel("ST-14", "Gheekanta", "GHK", StationManager.LINE_BLUE, "Underground", true, latitude = "23.0285", longitude = "72.5892"),
        StationModel("ST-15", "Kalupur Railway Station", "KLP", StationManager.LINE_BLUE, "Underground", true, latitude = "23.0267", longitude = "72.6009"),
        StationModel("ST-16", "Kankaria East", "KKE", StationManager.LINE_BLUE, "Underground", false, latitude = "23.0129", longitude = "72.6048"),
        StationModel("ST-17", "Apparel Park", "APK", StationManager.LINE_BLUE, "Elevated", true, latitude = "23.0056", longitude = "72.6164"),
        StationModel("ST-18", "Amraiwadi", "AMW", StationManager.LINE_BLUE, "Elevated", true, latitude = "23.0014", longitude = "72.6272"),
        StationModel("ST-19", "Rabari Colony", "RBC", StationManager.LINE_BLUE, "Elevated", true, latitude = "23.0012", longitude = "72.6378"),
        StationModel("ST-20", "Vastral", "VST", StationManager.LINE_BLUE, "Elevated", true, latitude = "23.0015", longitude = "72.6484"),
        StationModel("ST-21", "Nirant Cross Road", "NCR", StationManager.LINE_BLUE, "Elevated", true, latitude = "23.0018", longitude = "72.6585"),
        StationModel("ST-22", "Vastral Gam", "VSG", StationManager.LINE_BLUE, "Elevated", true, latitude = "23.0014", longitude = "72.6691"),
        StationModel("ST-23", "APMC", "APM", StationManager.LINE_RED, "Elevated", true, latitude = "22.9904", longitude = "72.5482"),
        StationModel("ST-24", "Jivraj Park", "JVP", StationManager.LINE_RED, "Elevated", true, latitude = "22.9985", longitude = "72.5487"),
        StationModel("ST-25", "Rajiv Nagar", "RJN", StationManager.LINE_RED, "Elevated", true, latitude = "23.0051", longitude = "72.5533"),
        StationModel("ST-26", "Shreyas", "SHR", StationManager.LINE_RED, "Elevated", true, latitude = "23.0098", longitude = "72.5599"),
        StationModel("ST-27", "Paldi", "PLD", StationManager.LINE_RED, "Elevated", true, latitude = "23.0138", longitude = "72.5665"),
        StationModel("ST-28", "Gandhigram", "GDG", StationManager.LINE_RED, "Elevated", true, latitude = "23.0258", longitude = "72.5701"),
        StationModel("ST-29", "Usmanpura", "USM", StationManager.LINE_RED, "Elevated", true, latitude = "23.0472", longitude = "72.5721"),
        StationModel("ST-30", "Vijay Nagar", "VJN", StationManager.LINE_RED, "Elevated", true, latitude = "23.0545", longitude = "72.5724"),
        StationModel("ST-31", "Vadaj", "VDJ", StationManager.LINE_RED, "Elevated", true, latitude = "23.0631", longitude = "72.5738"),
        StationModel("ST-32", "Ranip", "RNP", StationManager.LINE_RED, "Elevated", true, latitude = "23.0736", longitude = "72.5764"),
        StationModel("ST-33", "Sabarmati Railway Station", "SRS", StationManager.LINE_RED, "Elevated", true, latitude = "23.0819", longitude = "72.5861"),
        StationModel("ST-34", "AEC", "AEC", StationManager.LINE_RED, "Elevated", false, latitude = "23.0695", longitude = "72.5742"),
        StationModel("ST-35", "Koteshwar Road", "KTR", StationManager.LINE_GREEN, "Elevated", true, latitude = "23.1065", longitude = "72.6095"),
        StationModel("ST-36", "Vishwakarma College", "VKC", StationManager.LINE_GREEN, "Elevated", true, latitude = "23.1128", longitude = "72.6168"),
        StationModel("ST-37", "Tapovan Circle", "TPC", StationManager.LINE_GREEN, "Elevated", true, latitude = "23.1246", longitude = "72.6251"),
        StationModel("ST-38", "Narmada Canal", "NMC", StationManager.LINE_GREEN, "At-grade", true, latitude = "23.1371", longitude = "72.6324"),
        StationModel("ST-39", "GNLU", "GNL", StationManager.LINE_GREEN, "Elevated", true, latitude = "23.1544", longitude = "72.6656"),
        StationModel("ST-40", "PDEU", "PDU", StationManager.LINE_GREEN, "Elevated", true, latitude = "23.1563", longitude = "72.6669"),
        StationModel("ST-41", "GIFT City", "GFT", StationManager.LINE_GREEN, "Elevated", true, latitude = "23.1602", longitude = "72.6836"),
        StationModel("ST-42", "Sector 10A", "S10", StationManager.LINE_GREEN, "At-grade", false, latitude = "23.2156", longitude = "72.6512")
    )

    private fun seedStations(db: SQLiteDatabase) {
        defaultStationsList().forEachIndexed { index, station ->
            db.insert(TABLE_STATIONS, null, stationToContentValues(station, index + 1))
        }
    }

    private fun backfillStationCoordinates(db: SQLiteDatabase) {
        for (station in defaultStationsList()) {
            val values = ContentValues().apply {
                put(COL_ST_LATITUDE, station.latitude)
                put(COL_ST_LONGITUDE, station.longitude)
            }
            db.update(
                TABLE_STATIONS,
                values,
                "$COL_ST_ID = ? AND ($COL_ST_LATITUDE = '' OR $COL_ST_LONGITUDE = '')",
                arrayOf(station.id)
            )
        }
    }

    private fun seedUsers(db: SQLiteDatabase) {
        val initialUsers = listOf(
            UserModel("U-101", "Aarav Patel", "aarav.patel@Gmail.com", "ADMIN", "Active"),
            UserModel("U-102", "Raj Sharma", "rajsharma@gmail.com", "USER", "Active"),
            UserModel("U-103", "Karan patel", "karanpatel@gmail.co", "USER", "Unactive"),
            UserModel("U-104", "Priya Dave", "priya.dave@gmail.com", "USER", "Active"),
            UserModel("U-105", "Rohan Verma", "rohan.v@gmail.com", "USER", "Active"),
            UserModel("U-106", "Sneha Joshi", "sneha.j@gmail.com", "ADMIN", "Active"),
            UserModel("U-107", "Vikram Solanki", "vikram.s@gmail.com", "USER", "Unactive"),
            UserModel("U-108", "Ananya Desai", "ananya.d@gmail.com", "USER", "Active"),
            UserModel("U-109", "Manish Shah", "manish.shah@gmail.com", "USER", "Active")
        )

        initialUsers.forEachIndexed { index, user ->
            val values = ContentValues().apply {
                put(COL_U_ID, user.id)
                put(COL_U_NAME, user.name)
                put(COL_U_EMAIL, user.email)
                put(COL_U_ROLE, user.role)
                put(COL_U_STATUS, user.status)
                put(COL_U_SORT_ORDER, index + 1)
            }
            db.insert(TABLE_USERS, null, values)
        }
    }

    private fun seedTickets(db: SQLiteDatabase) {
        val baseTime = 1790000000000L
        val initialTickets = listOf(
            TicketModel(
                ticketId = "AMD202609200101",
                fromStation = "Thaltej",
                toStation = "Vastral Gam",
                passengers = 1,
                ticketType = "Single Journey",
                date = "20 Sep 2026",
                time = "06:45 PM",
                fare = 25.0,
                status = "PAID",
                paymentMethod = "UPI",
                qrData = "TicketID: AMD202609200101\nFrom: Thaltej\nTo: Vastral Gam\nPassengers: 1\nFare: ₹25.00\nStatus: PAID"
            ),
            TicketModel(
                ticketId = "AMD202609190204",
                fromStation = "Sabarmati",
                toStation = "Old High Court",
                passengers = 2,
                ticketType = "Single Journey",
                date = "19 Sep 2026",
                time = "09:30 AM",
                fare = 30.0,
                status = "PAID",
                paymentMethod = "Card",
                qrData = "TicketID: AMD202609190204\nFrom: Sabarmati\nTo: Old High Court\nPassengers: 2\nFare: ₹30.00\nStatus: PAID"
            ),
            TicketModel(
                ticketId = "AMD202609150012",
                fromStation = "AEC",
                toStation = "Kalupur",
                passengers = 1,
                ticketType = "Single Journey",
                date = "15 Sep 2026",
                time = "05:15 PM",
                fare = 20.0,
                status = "COMPLETED",
                paymentMethod = "UPI",
                qrData = "TicketID: AMD202609150012\nFrom: AEC\nTo: Kalupur\nPassengers: 1\nFare: ₹20.00\nStatus: COMPLETED"
            ),
            TicketModel(
                ticketId = "AMD202609100088",
                fromStation = "Gandhigram",
                toStation = "Ranip",
                passengers = 3,
                ticketType = "Return Journey",
                date = "10 Sep 2026",
                time = "11:20 AM",
                fare = 60.0,
                status = "EXPIRED",
                paymentMethod = "Net Banking",
                qrData = "TicketID: AMD202609100088\nFrom: Gandhigram\nTo: Ranip\nPassengers: 3\nFare: ₹60.00\nStatus: EXPIRED"
            ),
            TicketModel(
                ticketId = "AMD202609050042",
                fromStation = "Gheedakanta",
                toStation = "Vastral Gam",
                passengers = 1,
                ticketType = "Single Journey",
                date = "05 Sep 2026",
                time = "02:00 PM",
                fare = 25.0,
                status = "COMPLETED",
                paymentMethod = "UPI",
                qrData = "TicketID: AMD202609050042\nFrom: Gheedakanta\nTo: Vastral Gam\nPassengers: 1\nFare: ₹25.00\nStatus: COMPLETED"
            )
        )

        initialTickets.forEachIndexed { index, ticket ->
            val createdAt = baseTime - (index * 1000L)
            db.insert(TABLE_TICKETS, null, ticketToContentValues(ticket, createdAt))
        }
    }

    private fun seedAdminSettings(db: SQLiteDatabase) {
        val defaults = mapOf(
            KEY_ADMIN_NAME to "Brij Nagvadiya",
            KEY_ADMIN_MOBILE to "+91 97244 35691",
            KEY_SMS_NOTIFICATIONS to "true",
            KEY_DARK_MODE to "false",
            KEY_ADMIN_EMAIL to "admin@metro.com",
            KEY_ADMIN_PASSWORD to "admin123",
            KEY_ADMIN_LOGGED_IN to "false"
        )
        for ((k, v) in defaults) {
            val values = ContentValues().apply {
                put(COL_SET_KEY, k)
                put(COL_SET_VALUE, v)
            }
            db.insert(TABLE_ADMIN_SETTINGS, null, values)
        }
    }

    private fun seedAdminAuthDefaults(db: SQLiteDatabase) {
        val authDefaults = mapOf(
            KEY_ADMIN_EMAIL to "admin@metro.com",
            KEY_ADMIN_PASSWORD to "admin123",
            KEY_ADMIN_LOGGED_IN to "false"
        )
        for ((k, v) in authDefaults) {
            val values = ContentValues().apply {
                put(COL_SET_KEY, k)
                put(COL_SET_VALUE, v)
            }
            db.insertWithOnConflict(TABLE_ADMIN_SETTINGS, null, values, SQLiteDatabase.CONFLICT_IGNORE)
        }
    }

    private fun seedSavedStationsIfEmpty(db: SQLiteDatabase) {
        val count = db.rawQuery("SELECT COUNT(*) FROM $TABLE_SAVED_STATIONS", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
        if (count == 0) {
            seedSavedStations(db)
        }
    }

    private fun seedSavedStations(db: SQLiteDatabase) {
        val initialSaved = listOf(
            SavedStationItem("FAV-HOME", "Thaltej", "Home", "FAVORITE", "Blue Line • 1.2 km away"),
            SavedStationItem("FAV-WORK", "Old High Court", "Work", "FAVORITE", "Interchange • 4.8 km away"),
            SavedStationItem("REC-1", "Central Station", "Recent", "RECENT", "Hub for all metro lines"),
            SavedStationItem("REC-2", "Airport Terminal 4", "Recent", "RECENT", "International Departures"),
            SavedStationItem("REC-3", "University Park", "Recent", "RECENT", "East Campus Entrance")
        )
        initialSaved.forEachIndexed { index, item ->
            val values = ContentValues().apply {
                put(COL_SAVED_ID, item.id)
                put(COL_SAVED_NAME, item.stationName)
                put(COL_SAVED_TAG, item.tag)
                put(COL_SAVED_CATEGORY, item.category)
                put(COL_SAVED_SUBTITLE, item.subtitle)
                put(COL_SAVED_SORT_ORDER, index + 1)
            }
            db.insertWithOnConflict(TABLE_SAVED_STATIONS, null, values, SQLiteDatabase.CONFLICT_IGNORE)
        }
    }

    private fun seedPassengerPrefsIfEmpty(db: SQLiteDatabase) {
        val count = db.rawQuery("SELECT COUNT(*) FROM $TABLE_PASSENGER_PREFS", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
        if (count == 0) {
            seedPassengerPrefs(db)
        }
    }

    private fun seedPassengerPrefs(db: SQLiteDatabase) {
        val defaults = mapOf(
            PREF_USER_NAME to "Rahul Sharma",
            PREF_USER_PHONE to "+91 98765 43210",
            PREF_PUSH_NOTIFICATIONS to "true",
            PREF_SMS_ALERTS to "true",
            PREF_LOCATION_MODE to "Always",
            PREF_LANGUAGE to "English (US)",
            PREF_DARK_THEME to "false"
        )
        for ((k, v) in defaults) {
            val values = ContentValues().apply {
                put(COL_PREF_KEY, k)
                put(COL_PREF_VALUE, v)
            }
            db.insertWithOnConflict(TABLE_PASSENGER_PREFS, null, values, SQLiteDatabase.CONFLICT_IGNORE)
        }
    }

    private fun seedNotificationsIfEmpty(db: SQLiteDatabase) {
        val count = db.rawQuery("SELECT COUNT(*) FROM $TABLE_NOTIFICATIONS", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
        if (count == 0) {
            seedNotifications(db)
        }
    }

    private fun seedNotifications(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        val initial = listOf(
            NotificationModel(
                id = "NOTIF-1",
                title = "East-West Corridor On Time",
                subtitle = "NORMAL FREQUENCY: 5 MINS",
                message = "All trains between Thaltej Gam and Vastral Gam are operating normally with 5-minute peak frequency.",
                category = "ALERT",
                audience = "ALL",
                isRead = false,
                timeLabel = "5m ago",
                actionTarget = "MAP",
                createdAt = now - 300_000L
            ),
            NotificationModel(
                id = "NOTIF-2",
                title = "Unlimited Daily Metro Pass",
                subtitle = "FLAT ₹200.00 • ALL LINES",
                message = "Travel unlimited across Blue, Red, and Green corridors all day until 11:00 PM with a single QR pass.",
                category = "OFFER",
                audience = "PASSENGER",
                isRead = false,
                timeLabel = "1h ago",
                actionTarget = "DAILY_PASS",
                createdAt = now - 3_600_000L
            ),
            NotificationModel(
                id = "NOTIF-3",
                title = "Ticket Confirmed: Thaltej → Vastral Gam",
                subtitle = "PAID • ₹25.00 • QR READY",
                message = "Your metro ticket AMD202609200101 is active and ready to scan at automated entry turnstiles.",
                category = "TICKET",
                audience = "PASSENGER",
                isRead = false,
                timeLabel = "2h ago",
                actionTarget = "TICKET:AMD202609200101",
                createdAt = now - 7_200_000L
            ),
            NotificationModel(
                id = "NOTIF-4",
                title = "Old High Court Interchange Update",
                subtitle = "FACILITY NOTICE • GATE 2",
                message = "Escalators and lift access at Old High Court Gate 2 have reopened following scheduled safety inspection.",
                category = "ALERT",
                audience = "ALL",
                isRead = true,
                timeLabel = "Yesterday",
                actionTarget = "MAP",
                createdAt = now - 86_400_000L
            ),
            NotificationModel(
                id = "NOTIF-ADMIN-1",
                title = "4 Stations Currently Inactive",
                subtitle = "MAINTENANCE CHECK REQUIRED",
                message = "Motera Stadium (MOT), Kankaria East (KKE), AEC (AEC), and Sector 10A (S10) are marked inactive.",
                category = "ADMIN",
                audience = "ADMIN",
                isRead = false,
                timeLabel = "10m ago",
                actionTarget = "ADMIN_STATIONS",
                createdAt = now - 600_000L
            ),
            NotificationModel(
                id = "NOTIF-ADMIN-2",
                title = "Daily Ticketing & Revenue Sync",
                subtitle = "SYSTEM OPERATIONAL",
                message = "Automated fare collection and turnstile validation feeds are synced with local SQLite records.",
                category = "ADMIN",
                audience = "ADMIN",
                isRead = true,
                timeLabel = "1h ago",
                actionTarget = "ADMIN_TICKETS",
                createdAt = now - 3_500_000L
            )
        )

        for (item in initial) {
            db.insertWithOnConflict(
                TABLE_NOTIFICATIONS,
                null,
                notificationToContentValues(item),
                SQLiteDatabase.CONFLICT_IGNORE
            )
        }
    }

    // ==================== STATIONS DAO ====================

    fun getStations(query: String = "", lineFilter: String = StationManager.LINE_ALL): List<StationModel> {
        val db = readableDatabase
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()

        if (lineFilter != StationManager.LINE_ALL) {
            clauses.add("LOWER($COL_ST_LINE) = LOWER(?)")
            args.add(lineFilter)
        }

        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            val pattern = "%$trimmed%"
            clauses.add("($COL_ST_NAME LIKE ? COLLATE NOCASE OR $COL_ST_CODE LIKE ? COLLATE NOCASE OR $COL_ST_TYPE LIKE ? COLLATE NOCASE)")
            args.add(pattern)
            args.add(pattern)
            args.add(pattern)
        }

        val whereClause = if (clauses.isEmpty()) null else clauses.joinToString(" AND ")
        val result = mutableListOf<StationModel>()
        db.query(
            TABLE_STATIONS,
            null,
            whereClause,
            if (args.isEmpty()) null else args.toTypedArray(),
            null,
            null,
            "$COL_ST_SORT_ORDER ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(cursorToStation(cursor))
            }
        }
        return result
    }

    fun getActiveStationNames(): List<String> {
        val names = mutableListOf<String>()
        readableDatabase.query(
            TABLE_STATIONS,
            arrayOf(COL_ST_NAME),
            "$COL_ST_IS_ACTIVE = 1",
            null,
            null,
            null,
            "$COL_ST_SORT_ORDER ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                names.add(cursor.getString(0))
            }
        }
        return names
    }

    fun getStationById(id: String): StationModel? {
        readableDatabase.query(
            TABLE_STATIONS,
            null,
            "$COL_ST_ID = ?",
            arrayOf(id),
            null,
            null,
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursorToStation(cursor) else null
        }
    }

    fun getStationCount(lineFilter: String = StationManager.LINE_ALL, activeOnly: Boolean? = null): Int {
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()

        if (lineFilter != StationManager.LINE_ALL) {
            clauses.add("LOWER($COL_ST_LINE) = LOWER(?)")
            args.add(lineFilter)
        }
        if (activeOnly != null) {
            clauses.add("$COL_ST_IS_ACTIVE = ?")
            args.add(if (activeOnly) "1" else "0")
        }

        val whereSql = if (clauses.isEmpty()) "" else " WHERE ${clauses.joinToString(" AND ")}"
        readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_STATIONS$whereSql", args.toTypedArray()).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    fun insertStation(station: StationModel) {
        val db = writableDatabase
        val minOrder = queryMinSortOrder(db, TABLE_STATIONS, COL_ST_SORT_ORDER)
        db.insertWithOnConflict(
            TABLE_STATIONS,
            null,
            stationToContentValues(station, minOrder - 1),
            SQLiteDatabase.CONFLICT_REPLACE
        )
        addNotification(
            title = "New Station Added: ${station.name}",
            subtitle = "${station.code} • ${station.line.uppercase()}",
            message = "${station.name} (${station.type}) has been added to ${station.line}.",
            category = "ALERT",
            audience = "ALL",
            actionTarget = "MAP"
        )
    }

    fun updateStation(station: StationModel) {
        val existing = getStationById(station.id)
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_ST_NAME, station.name)
            put(COL_ST_CODE, station.code)
            put(COL_ST_LINE, station.line)
            put(COL_ST_TYPE, station.type)
            put(COL_ST_IS_ACTIVE, if (station.isActive) 1 else 0)
            put(COL_ST_ADDRESS, station.address)
            put(COL_ST_LATITUDE, station.latitude)
            put(COL_ST_LONGITUDE, station.longitude)
            put(COL_ST_HAS_PARKING, if (station.hasParking) 1 else 0)
            put(COL_ST_HAS_LIFT, if (station.hasLift) 1 else 0)
            put(COL_ST_HAS_ESCALATOR, if (station.hasEscalator) 1 else 0)
            put(COL_ST_HAS_RESTROOM, if (station.hasRestroom) 1 else 0)
            put(COL_ST_HAS_TICKET_COUNTER, if (station.hasTicketCounter) 1 else 0)
        }
        db.beginTransaction()
        try {
            db.update(TABLE_STATIONS, values, "$COL_ST_ID = ?", arrayOf(station.id))
            if (existing != null && !existing.name.equals(station.name, ignoreCase = false)) {
                propagateStationRename(db, existing.name, station.name)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        val statusText = if (station.isActive) "Active & Operational" else "Inactive (Maintenance)"
        addNotification(
            title = "Station Update: ${station.name} (${station.code})",
            subtitle = "${station.line.uppercase()} • ${statusText.uppercase()}",
            message = "${station.name} on ${station.line} is now $statusText.",
            category = "ALERT",
            audience = "ALL",
            actionTarget = "MAP"
        )
    }

    /**
     * Renames a station and propagates the new name to saved stations and tickets
     * so the updated station name appears everywhere in the app.
     */
    fun renameStationAndReferences(stationId: String, newName: String): Boolean {
        val trimmedName = newName.trim()
        if (trimmedName.length < 2) return false
        val existing = getStationById(stationId) ?: return false
        val oldName = existing.name
        if (oldName == trimmedName) return true

        val db = writableDatabase
        db.beginTransaction()
        try {
            val values = ContentValues().apply {
                put(COL_ST_NAME, trimmedName)
            }
            val updatedRows = db.update(TABLE_STATIONS, values, "$COL_ST_ID = ?", arrayOf(stationId))
            if (updatedRows <= 0) return false
            propagateStationRename(db, oldName, trimmedName)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }

        addNotification(
            title = "Station Renamed: $oldName → $trimmedName",
            subtitle = "${existing.code} • ${existing.line.uppercase()}",
            message = "$oldName has been renamed to $trimmedName on ${existing.line}.",
            category = "ALERT",
            audience = "ALL",
            actionTarget = "MAP"
        )
        return true
    }

    private fun propagateStationRename(db: SQLiteDatabase, oldName: String, newName: String) {
        val savedValues = ContentValues().apply {
            put(COL_SAVED_NAME, newName)
        }
        db.update(TABLE_SAVED_STATIONS, savedValues, "LOWER($COL_SAVED_NAME) = LOWER(?)", arrayOf(oldName))

        val fromValues = ContentValues().apply {
            put(COL_T_FROM, newName)
        }
        db.update(TABLE_TICKETS, fromValues, "LOWER($COL_T_FROM) = LOWER(?)", arrayOf(oldName))

        val toValues = ContentValues().apply {
            put(COL_T_TO, newName)
        }
        db.update(TABLE_TICKETS, toValues, "LOWER($COL_T_TO) = LOWER(?)", arrayOf(oldName))
    }

    fun deleteStation(id: String) {
        writableDatabase.delete(TABLE_STATIONS, "$COL_ST_ID = ?", arrayOf(id))
    }

    // ==================== USERS DAO ====================

    fun getUsers(page: Int = 1, pageSize: Int = 3, query: String = "", roleFilter: String = "ALL"): List<UserModel> {
        val (whereClause, args) = buildUserFilter(query, roleFilter)
        val offset = ((page - 1).coerceAtLeast(0)) * pageSize

        val users = mutableListOf<UserModel>()
        readableDatabase.query(
            TABLE_USERS,
            null,
            whereClause,
            args,
            null,
            null,
            "$COL_U_SORT_ORDER ASC",
            "$offset,$pageSize"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                users.add(cursorToUser(cursor))
            }
        }
        return users
    }

    fun getUsersCount(): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_USERS", null).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    fun getTotalUserPages(pageSize: Int = 3, query: String = "", roleFilter: String = "ALL"): Int {
        val (whereClause, args) = buildUserFilter(query, roleFilter)
        val whereSql = if (whereClause == null) "" else " WHERE $whereClause"
        val count = readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_USERS$whereSql", args).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
        return if (count == 0) 1 else ((count - 1) / pageSize) + 1
    }

    private fun migrateUsersMobileColumnV6(db: SQLiteDatabase) {
        var hasMobileColumn = false
        db.rawQuery("PRAGMA table_info($TABLE_USERS)", null).use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (nameIdx >= 0 && cursor.getString(nameIdx) == COL_U_MOBILE) {
                    hasMobileColumn = true
                    break
                }
            }
        }
        if (!hasMobileColumn) {
            db.execSQL("ALTER TABLE $TABLE_USERS ADD COLUMN $COL_U_MOBILE TEXT")
        }
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_users_mobile_unique ON $TABLE_USERS($COL_U_MOBILE)")
    }

    fun insertUser(user: UserModel) {
        val db = writableDatabase
        val minOrder = queryMinSortOrder(db, TABLE_USERS, COL_U_SORT_ORDER)
        val normalizedMobile = user.mobileNumber?.trim()?.takeIf { it.isNotEmpty() }?.let {
            ValidationUtils.formatIndianE164(it)
        }
        val values = ContentValues().apply {
            put(COL_U_ID, user.id)
            put(COL_U_NAME, user.name)
            put(COL_U_EMAIL, user.email)
            if (normalizedMobile != null) {
                put(COL_U_MOBILE, normalizedMobile)
            } else {
                putNull(COL_U_MOBILE)
            }
            put(COL_U_ROLE, user.role)
            put(COL_U_STATUS, user.status)
            put(COL_U_SORT_ORDER, minOrder - 1)
        }
        db.insertWithOnConflict(TABLE_USERS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun isMobileRegistered(rawMobile: String): Boolean {
        return getUserByMobile(rawMobile) != null
    }

    fun getUserByMobile(rawMobile: String): UserModel? {
        val digits10 = ValidationUtils.extractIndianMobile10(rawMobile)
        if (digits10.length != 10) return null
        val e164 = "+91$digits10"
        readableDatabase.query(
            TABLE_USERS,
            null,
            "$COL_U_MOBILE = ? OR $COL_U_MOBILE = ?",
            arrayOf(e164, digits10),
            null,
            null,
            null,
            "1"
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursorToUser(cursor) else null
        }
    }

    /**
     * Inserts a newly registered passenger into SQLite `users` enforcing a unique `mobile_number`.
     * Returns false if the mobile number already exists.
     */
    fun registerNewUser(name: String, rawMobile: String): Boolean {
        val cleanName = name.trim()
        val e164Phone = ValidationUtils.formatIndianE164(rawMobile)
        if (cleanName.isEmpty() || !ValidationUtils.isValidIndianMobile(rawMobile)) return false
        if (isMobileRegistered(e164Phone)) return false

        val db = writableDatabase
        val minOrder = queryMinSortOrder(db, TABLE_USERS, COL_U_SORT_ORDER)
        val normalizedEmail = cleanName.lowercase().replace(Regex("[^a-z0-9]"), "") + "@metro.in"
        val values = ContentValues().apply {
            put(COL_U_ID, "U-${System.currentTimeMillis() % 100000}")
            put(COL_U_NAME, cleanName)
            put(COL_U_EMAIL, normalizedEmail)
            put(COL_U_MOBILE, e164Phone)
            put(COL_U_ROLE, "USER")
            put(COL_U_STATUS, "Active")
            put(COL_U_SORT_ORDER, minOrder - 1)
        }

        return try {
            val rowId = db.insertOrThrow(TABLE_USERS, null, values)
            if (rowId != -1L) {
                setPassengerPref(PREF_USER_NAME, cleanName)
                setPassengerPref(PREF_USER_PHONE, ValidationUtils.formatIndianDisplay(e164Phone))
                true
            } else {
                false
            }
        } catch (_: SQLiteConstraintException) {
            false
        }
    }

    fun registerOrSyncUser(name: String?, phone: String) {
        val existing = getUserByMobile(phone)
        if (existing != null) {
            setPassengerPref(PREF_USER_NAME, existing.name)
            setPassengerPref(PREF_USER_PHONE, ValidationUtils.formatIndianDisplay(phone))
            return
        }

        val cleanName = name?.trim().orEmpty()
        if (cleanName.isNotEmpty()) {
            registerNewUser(cleanName, phone)
        } else {
            setPassengerPref(PREF_USER_PHONE, ValidationUtils.formatIndianDisplay(phone))
        }
    }

    fun updateUser(id: String, name: String, email: String, role: String, status: String) {
        val values = ContentValues().apply {
            put(COL_U_NAME, name)
            put(COL_U_EMAIL, email)
            put(COL_U_ROLE, role)
            put(COL_U_STATUS, status)
        }
        writableDatabase.update(TABLE_USERS, values, "$COL_U_ID = ?", arrayOf(id))
    }

    fun deleteUser(id: String) {
        writableDatabase.delete(TABLE_USERS, "$COL_U_ID = ?", arrayOf(id))
    }

    // ==================== TICKETS DAO ====================

    fun getAllTickets(): List<TicketModel> = queryTickets(null, null)

    fun getActiveTickets(): List<TicketModel> = queryTickets("$COL_T_STATUS = ?", arrayOf("PAID"))

    fun getHistoryTickets(): List<TicketModel> =
        queryTickets("$COL_T_STATUS IN (?, ?)", arrayOf("COMPLETED", "EXPIRED"))

    fun insertTicket(ticket: TicketModel) {
        writableDatabase.insertWithOnConflict(
            TABLE_TICKETS,
            null,
            ticketToContentValues(ticket, System.currentTimeMillis()),
            SQLiteDatabase.CONFLICT_REPLACE
        )
        addNotification(
            title = "Ticket Confirmed: ${ticket.fromStation} → ${ticket.toStation}",
            subtitle = "${ticket.status} • ₹${"%.2f".format(ticket.fare)}",
            message = "Ticket ${ticket.ticketId} (${ticket.ticketType}) for ${ticket.passengers} passenger(s) is ready to scan.",
            category = "TICKET",
            audience = "PASSENGER",
            actionTarget = "TICKET:${ticket.ticketId}"
        )
        addNotification(
            title = "New Booking: ${ticket.ticketId}",
            subtitle = "${ticket.paymentMethod.uppercase()} • ₹${"%.2f".format(ticket.fare)}",
            message = "Route ${ticket.fromStation} → ${ticket.toStation} (${ticket.passengers} passenger(s)) booked.",
            category = "ADMIN",
            audience = "ADMIN",
            actionTarget = "ADMIN_TICKETS"
        )
    }

    fun updateTicketStatus(ticketId: String, status: String) {
        val values = ContentValues().apply {
            put(COL_T_STATUS, status)
        }
        writableDatabase.update(TABLE_TICKETS, values, "$COL_T_ID = ?", arrayOf(ticketId))
        addNotification(
            title = "Ticket $ticketId Updated",
            subtitle = "STATUS: ${status.uppercase()}",
            message = "Your metro ticket $ticketId status has been updated to $status.",
            category = "TICKET",
            audience = "PASSENGER",
            actionTarget = "TICKET:$ticketId"
        )
    }

    fun getTicketById(ticketId: String): TicketModel? {
        readableDatabase.query(
            TABLE_TICKETS,
            null,
            "$COL_T_ID = ?",
            arrayOf(ticketId),
            null,
            null,
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursorToTicket(cursor) else null
        }
    }

    fun getTicketsCountByStatus(status: String? = null): Int {
        val sql = if (status == null) {
            "SELECT COUNT(*) FROM $TABLE_TICKETS"
        } else {
            "SELECT COUNT(*) FROM $TABLE_TICKETS WHERE UPPER($COL_T_STATUS) = UPPER(?)"
        }
        val args = if (status == null) emptyArray() else arrayOf(status)
        readableDatabase.rawQuery(sql, args).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    fun getTotalRevenue(): Double {
        readableDatabase.rawQuery(
            "SELECT COALESCE(SUM($COL_T_FARE), 0.0) FROM $TABLE_TICKETS WHERE UPPER($COL_T_STATUS) != 'EXPIRED'",
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getDouble(0) else 0.0
        }
    }

    fun getRevenueByPaymentMethod(keyword: String): Double {
        readableDatabase.rawQuery(
            "SELECT COALESCE(SUM($COL_T_FARE), 0.0) FROM $TABLE_TICKETS WHERE LOWER($COL_T_PAYMENT_METHOD) LIKE LOWER(?) AND UPPER($COL_T_STATUS) != 'EXPIRED'",
            arrayOf("%$keyword%")
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getDouble(0) else 0.0
        }
    }

    // ==================== SAVED STATIONS DAO ====================

    fun getSavedStations(category: String? = null): List<SavedStationItem> {
        val selection = if (category == null) null else "$COL_SAVED_CATEGORY = ?"
        val args = if (category == null) null else arrayOf(category)
        val items = mutableListOf<SavedStationItem>()
        readableDatabase.query(
            TABLE_SAVED_STATIONS,
            null,
            selection,
            args,
            null,
            null,
            "$COL_SAVED_SORT_ORDER ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                items.add(
                    SavedStationItem(
                        id = cursor.getString(cursor.getColumnIndexOrThrow(COL_SAVED_ID)),
                        stationName = cursor.getString(cursor.getColumnIndexOrThrow(COL_SAVED_NAME)),
                        tag = cursor.getString(cursor.getColumnIndexOrThrow(COL_SAVED_TAG)),
                        category = cursor.getString(cursor.getColumnIndexOrThrow(COL_SAVED_CATEGORY)),
                        subtitle = cursor.getString(cursor.getColumnIndexOrThrow(COL_SAVED_SUBTITLE))
                    )
                )
            }
        }
        return items
    }

    fun saveFavoriteStation(id: String, stationName: String, tag: String) {
        val values = ContentValues().apply {
            put(COL_SAVED_ID, id)
            put(COL_SAVED_NAME, stationName)
            put(COL_SAVED_TAG, tag)
            put(COL_SAVED_CATEGORY, "FAVORITE")
            put(COL_SAVED_SUBTITLE, "Saved $tag Station")
            put(COL_SAVED_SORT_ORDER, if (id == "FAV-HOME") 1 else 2)
        }
        writableDatabase.insertWithOnConflict(TABLE_SAVED_STATIONS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun addCustomSavedStation(stationName: String, tag: String, subtitle: String) {
        val db = writableDatabase
        val minOrder = queryMinSortOrder(db, TABLE_SAVED_STATIONS, COL_SAVED_SORT_ORDER)
        val values = ContentValues().apply {
            put(COL_SAVED_ID, "CUSTOM-${System.currentTimeMillis()}")
            put(COL_SAVED_NAME, stationName)
            put(COL_SAVED_TAG, tag)
            put(COL_SAVED_CATEGORY, "CUSTOM")
            put(COL_SAVED_SUBTITLE, subtitle)
            put(COL_SAVED_SORT_ORDER, minOrder - 1)
        }
        db.insertWithOnConflict(TABLE_SAVED_STATIONS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun clearRecentSavedStations() {
        writableDatabase.delete(TABLE_SAVED_STATIONS, "$COL_SAVED_CATEGORY = ?", arrayOf("RECENT"))
    }

    fun deleteSavedStation(id: String) {
        writableDatabase.delete(TABLE_SAVED_STATIONS, "$COL_SAVED_ID = ?", arrayOf(id))
    }

    // ==================== PASSENGER & ADMIN PREFS DAO ====================

    fun getPassengerPref(key: String, defaultValue: String = ""): String {
        readableDatabase.query(
            TABLE_PASSENGER_PREFS,
            arrayOf(COL_PREF_VALUE),
            "$COL_PREF_KEY = ?",
            arrayOf(key),
            null,
            null,
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getString(0) else defaultValue
        }
    }

    fun setPassengerPref(key: String, value: String) {
        val values = ContentValues().apply {
            put(COL_PREF_KEY, key)
            put(COL_PREF_VALUE, value)
        }
        writableDatabase.insertWithOnConflict(TABLE_PASSENGER_PREFS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getAdminSetting(key: String, defaultValue: String = ""): String {
        readableDatabase.query(
            TABLE_ADMIN_SETTINGS,
            arrayOf(COL_SET_VALUE),
            "$COL_SET_KEY = ?",
            arrayOf(key),
            null,
            null,
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getString(0) else defaultValue
        }
    }

    fun setAdminSetting(key: String, value: String) {
        val values = ContentValues().apply {
            put(COL_SET_KEY, key)
            put(COL_SET_VALUE, value)
        }
        writableDatabase.insertWithOnConflict(
            TABLE_ADMIN_SETTINGS,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun isAdminLoggedIn(): Boolean {
        return getAdminSetting(KEY_ADMIN_LOGGED_IN, "false").equals("true", ignoreCase = true)
    }

    fun setAdminLoggedIn(loggedIn: Boolean) {
        setAdminSetting(KEY_ADMIN_LOGGED_IN, loggedIn.toString())
    }

    fun authenticateAdmin(identifier: String, password: String): Boolean {
        val cleanInput = identifier.trim()
        val storedEmail = getAdminSetting(KEY_ADMIN_EMAIL, "admin@metro.com")
        val storedPassword = getAdminSetting(KEY_ADMIN_PASSWORD, "admin123")
        val storedMobile = getAdminSetting(KEY_ADMIN_MOBILE, "+91 97244 35691")
            .replace(" ", "").replace("-", "")
        val normalizedInputPhone = cleanInput.replace(" ", "").replace("-", "")

        if (password != storedPassword) return false

        val matchesStoredAdmin = cleanInput.equals(storedEmail, ignoreCase = true) ||
            (normalizedInputPhone.isNotEmpty() && (normalizedInputPhone == storedMobile ||
                storedMobile.endsWith(normalizedInputPhone)))

        if (matchesStoredAdmin) {
            setAdminLoggedIn(true)
            return true
        }

        // Also allow active users with ADMIN role in the SQLite users table
        val adminUserName = readableDatabase.rawQuery(
            """
            SELECT $COL_U_NAME FROM $TABLE_USERS
            WHERE LOWER($COL_U_EMAIL) = LOWER(?) AND LOWER($COL_U_ROLE) = 'admin' AND LOWER($COL_U_STATUS) = 'active'
            LIMIT 1
            """.trimIndent(),
            arrayOf(cleanInput)
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }

        return if (adminUserName != null) {
            setAdminSetting(KEY_ADMIN_NAME, adminUserName)
            setAdminLoggedIn(true)
            true
        } else {
            false
        }
    }

    // ==================== NOTIFICATIONS DAO ====================

    fun getNotifications(audience: String = "PASSENGER", categoryFilter: String = "ALL"): List<NotificationModel> {
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()

        if (audience == "ADMIN") {
            clauses.add("$COL_N_AUDIENCE IN ('ADMIN', 'ALL')")
        } else {
            clauses.add("$COL_N_AUDIENCE IN ('PASSENGER', 'ALL')")
        }

        if (categoryFilter != "ALL") {
            clauses.add("UPPER($COL_N_CATEGORY) = UPPER(?)")
            args.add(categoryFilter)
        }

        val list = mutableListOf<NotificationModel>()
        readableDatabase.query(
            TABLE_NOTIFICATIONS,
            null,
            clauses.joinToString(" AND "),
            args.toTypedArray(),
            null,
            null,
            "$COL_N_CREATED_AT DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursorToNotification(cursor))
            }
        }
        return list
    }

    fun getUnreadNotificationsCount(audience: String = "PASSENGER"): Int {
        val audienceClause = if (audience == "ADMIN") {
            "$COL_N_AUDIENCE IN ('ADMIN', 'ALL')"
        } else {
            "$COL_N_AUDIENCE IN ('PASSENGER', 'ALL')"
        }
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM $TABLE_NOTIFICATIONS WHERE $audienceClause AND $COL_N_IS_READ = 0",
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    fun addNotification(
        title: String,
        subtitle: String,
        message: String,
        category: String = "ALERT",
        audience: String = "ALL",
        actionTarget: String = ""
    ) {
        val now = System.currentTimeMillis()
        val item = NotificationModel(
            id = "N-${now}-${(100..999).random()}",
            title = title,
            subtitle = subtitle,
            message = message,
            category = category,
            audience = audience,
            isRead = false,
            timeLabel = "Just now",
            actionTarget = actionTarget,
            createdAt = now
        )
        writableDatabase.insertWithOnConflict(
            TABLE_NOTIFICATIONS,
            null,
            notificationToContentValues(item),
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun markNotificationRead(id: String) {
        val values = ContentValues().apply { put(COL_N_IS_READ, 1) }
        writableDatabase.update(TABLE_NOTIFICATIONS, values, "$COL_N_ID = ?", arrayOf(id))
    }

    fun markAllNotificationsRead(audience: String = "PASSENGER") {
        val values = ContentValues().apply { put(COL_N_IS_READ, 1) }
        val whereClause = if (audience == "ADMIN") {
            "$COL_N_AUDIENCE IN ('ADMIN', 'ALL')"
        } else {
            "$COL_N_AUDIENCE IN ('PASSENGER', 'ALL')"
        }
        writableDatabase.update(TABLE_NOTIFICATIONS, values, whereClause, null)
    }

    fun deleteNotification(id: String) {
        writableDatabase.delete(TABLE_NOTIFICATIONS, "$COL_N_ID = ?", arrayOf(id))
    }

    fun clearNotifications(audience: String = "PASSENGER") {
        val whereClause = if (audience == "ADMIN") {
            "$COL_N_AUDIENCE IN ('ADMIN', 'ALL')"
        } else {
            "$COL_N_AUDIENCE IN ('PASSENGER', 'ALL')"
        }
        writableDatabase.delete(TABLE_NOTIFICATIONS, whereClause, null)
    }

    private fun notificationToContentValues(item: NotificationModel): ContentValues {
        return ContentValues().apply {
            put(COL_N_ID, item.id)
            put(COL_N_TITLE, item.title)
            put(COL_N_SUBTITLE, item.subtitle)
            put(COL_N_MESSAGE, item.message)
            put(COL_N_CATEGORY, item.category)
            put(COL_N_AUDIENCE, item.audience)
            put(COL_N_IS_READ, if (item.isRead) 1 else 0)
            put(COL_N_TIME_LABEL, item.timeLabel)
            put(COL_N_ACTION_TARGET, item.actionTarget)
            put(COL_N_CREATED_AT, item.createdAt)
        }
    }

    private fun cursorToNotification(cursor: Cursor): NotificationModel {
        return NotificationModel(
            id = cursor.getString(cursor.getColumnIndexOrThrow(COL_N_ID)),
            title = cursor.getString(cursor.getColumnIndexOrThrow(COL_N_TITLE)),
            subtitle = cursor.getString(cursor.getColumnIndexOrThrow(COL_N_SUBTITLE)),
            message = cursor.getString(cursor.getColumnIndexOrThrow(COL_N_MESSAGE)),
            category = cursor.getString(cursor.getColumnIndexOrThrow(COL_N_CATEGORY)),
            audience = cursor.getString(cursor.getColumnIndexOrThrow(COL_N_AUDIENCE)),
            isRead = cursor.getInt(cursor.getColumnIndexOrThrow(COL_N_IS_READ)) == 1,
            timeLabel = cursor.getString(cursor.getColumnIndexOrThrow(COL_N_TIME_LABEL)),
            actionTarget = cursor.getString(cursor.getColumnIndexOrThrow(COL_N_ACTION_TARGET)),
            createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_N_CREATED_AT))
        )
    }

    // ==================== HELPERS ====================

    private fun queryMinSortOrder(db: SQLiteDatabase, table: String, column: String): Int {
        db.rawQuery("SELECT COALESCE(MIN($column), 1) FROM $table", null).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 1
        }
    }

    private fun buildUserFilter(query: String, roleFilter: String): Pair<String?, Array<String>?> {
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()

        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            val pattern = "%$trimmed%"
            clauses.add(
                "($COL_U_NAME LIKE ? COLLATE NOCASE OR $COL_U_EMAIL LIKE ? COLLATE NOCASE OR COALESCE($COL_U_MOBILE, '') LIKE ?)"
            )
            args.add(pattern)
            args.add(pattern)
            args.add(pattern)
        }

        when (roleFilter) {
            "ADMIN" -> {
                clauses.add("LOWER($COL_U_ROLE) = ?")
                args.add("admin")
            }
            "USER" -> {
                clauses.add("LOWER($COL_U_ROLE) = ?")
                args.add("user")
            }
            "ACTIVE" -> {
                clauses.add("LOWER($COL_U_STATUS) = ?")
                args.add("active")
            }
            "UNACTIVE" -> {
                clauses.add("LOWER($COL_U_STATUS) = ?")
                args.add("unactive")
            }
        }

        val whereClause = if (clauses.isEmpty()) null else clauses.joinToString(" AND ")
        val whereArgs = if (args.isEmpty()) null else args.toTypedArray()
        return whereClause to whereArgs
    }

    private fun queryTickets(selection: String?, selectionArgs: Array<String>?): List<TicketModel> {
        val tickets = mutableListOf<TicketModel>()
        readableDatabase.query(
            TABLE_TICKETS,
            null,
            selection,
            selectionArgs,
            null,
            null,
            "$COL_T_CREATED_AT DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                tickets.add(cursorToTicket(cursor))
            }
        }
        return tickets
    }

    private fun stationToContentValues(station: StationModel, sortOrder: Int): ContentValues {
        return ContentValues().apply {
            put(COL_ST_ID, station.id)
            put(COL_ST_NAME, station.name)
            put(COL_ST_CODE, station.code)
            put(COL_ST_LINE, station.line)
            put(COL_ST_TYPE, station.type)
            put(COL_ST_IS_ACTIVE, if (station.isActive) 1 else 0)
            put(COL_ST_ADDRESS, station.address)
            put(COL_ST_LATITUDE, station.latitude)
            put(COL_ST_LONGITUDE, station.longitude)
            put(COL_ST_HAS_PARKING, if (station.hasParking) 1 else 0)
            put(COL_ST_HAS_LIFT, if (station.hasLift) 1 else 0)
            put(COL_ST_HAS_ESCALATOR, if (station.hasEscalator) 1 else 0)
            put(COL_ST_HAS_RESTROOM, if (station.hasRestroom) 1 else 0)
            put(COL_ST_HAS_TICKET_COUNTER, if (station.hasTicketCounter) 1 else 0)
            put(COL_ST_SORT_ORDER, sortOrder)
        }
    }

    private fun cursorToStation(cursor: Cursor): StationModel {
        return StationModel(
            id = cursor.getString(cursor.getColumnIndexOrThrow(COL_ST_ID)),
            name = cursor.getString(cursor.getColumnIndexOrThrow(COL_ST_NAME)),
            code = cursor.getString(cursor.getColumnIndexOrThrow(COL_ST_CODE)),
            line = cursor.getString(cursor.getColumnIndexOrThrow(COL_ST_LINE)),
            type = cursor.getString(cursor.getColumnIndexOrThrow(COL_ST_TYPE)),
            isActive = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ST_IS_ACTIVE)) == 1,
            address = cursor.getString(cursor.getColumnIndexOrThrow(COL_ST_ADDRESS)),
            latitude = cursor.getString(cursor.getColumnIndexOrThrow(COL_ST_LATITUDE)),
            longitude = cursor.getString(cursor.getColumnIndexOrThrow(COL_ST_LONGITUDE)),
            hasParking = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ST_HAS_PARKING)) == 1,
            hasLift = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ST_HAS_LIFT)) == 1,
            hasEscalator = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ST_HAS_ESCALATOR)) == 1,
            hasRestroom = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ST_HAS_RESTROOM)) == 1,
            hasTicketCounter = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ST_HAS_TICKET_COUNTER)) == 1
        )
    }

    private fun cursorToUser(cursor: Cursor): UserModel {
        val mobileIdx = cursor.getColumnIndex(COL_U_MOBILE)
        val mobile = if (mobileIdx >= 0 && !cursor.isNull(mobileIdx)) {
            cursor.getString(mobileIdx)
        } else {
            null
        }
        return UserModel(
            id = cursor.getString(cursor.getColumnIndexOrThrow(COL_U_ID)),
            name = cursor.getString(cursor.getColumnIndexOrThrow(COL_U_NAME)),
            email = cursor.getString(cursor.getColumnIndexOrThrow(COL_U_EMAIL)),
            role = cursor.getString(cursor.getColumnIndexOrThrow(COL_U_ROLE)),
            status = cursor.getString(cursor.getColumnIndexOrThrow(COL_U_STATUS)),
            mobileNumber = mobile
        )
    }

    private fun ticketToContentValues(ticket: TicketModel, createdAt: Long): ContentValues {
        return ContentValues().apply {
            put(COL_T_ID, ticket.ticketId)
            put(COL_T_FROM, ticket.fromStation)
            put(COL_T_TO, ticket.toStation)
            put(COL_T_PASSENGERS, ticket.passengers)
            put(COL_T_TYPE, ticket.ticketType)
            put(COL_T_DATE, ticket.date)
            put(COL_T_TIME, ticket.time)
            put(COL_T_FARE, ticket.fare)
            put(COL_T_STATUS, ticket.status)
            put(COL_T_PAYMENT_METHOD, ticket.paymentMethod)
            put(COL_T_QR_DATA, ticket.qrData)
            put(COL_T_CREATED_AT, createdAt)
        }
    }

    private fun cursorToTicket(cursor: Cursor): TicketModel {
        return TicketModel(
            ticketId = cursor.getString(cursor.getColumnIndexOrThrow(COL_T_ID)),
            fromStation = cursor.getString(cursor.getColumnIndexOrThrow(COL_T_FROM)),
            toStation = cursor.getString(cursor.getColumnIndexOrThrow(COL_T_TO)),
            passengers = cursor.getInt(cursor.getColumnIndexOrThrow(COL_T_PASSENGERS)),
            ticketType = cursor.getString(cursor.getColumnIndexOrThrow(COL_T_TYPE)),
            date = cursor.getString(cursor.getColumnIndexOrThrow(COL_T_DATE)),
            time = cursor.getString(cursor.getColumnIndexOrThrow(COL_T_TIME)),
            fare = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_T_FARE)),
            status = cursor.getString(cursor.getColumnIndexOrThrow(COL_T_STATUS)),
            paymentMethod = cursor.getString(cursor.getColumnIndexOrThrow(COL_T_PAYMENT_METHOD)),
            qrData = cursor.getString(cursor.getColumnIndexOrThrow(COL_T_QR_DATA))
        )
    }
}
