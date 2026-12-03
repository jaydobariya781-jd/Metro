package com.example.m1

import android.app.Activity
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import com.example.m1.db.MetroDatabaseHelper
import java.util.Locale
import java.util.WeakHashMap

/**
 * Applies user-selected display language (English US, English IN, Gujarati, Hindi)
 * dynamically across all Passenger (User) screens while keeping Admin screens independent.
 */
object UserLanguageHelper {

    enum class Lang { EN_US, EN_IN, GU, HI }

    private data class TextSnapshot(
        var originalText: String? = null,
        var originalHint: String? = null,
        var lastAppliedText: String? = null,
        var lastAppliedHint: String? = null
    )

    private data class LocalizedPair(val gu: String, val hi: String)

    private val snapshots = WeakHashMap<View, TextSnapshot>()

    private val TRANSLATIONS: Map<String, LocalizedPair> = mapOf(
        // App & Greetings
        "Ahmedabad Metro" to LocalizedPair("અમદાવાદ મેટ્રો", "अहमदाबाद मेट्रो"),
        "Welcome to\nAhmedabad Metro" to LocalizedPair("અમદાવાદ મેટ્રોમાં\nઆપનું સ્વાગત છે", "अहमदाबाद मेट्रो में\nआपका स्वागत है"),
        "Swift & Sustainable\nTravel" to LocalizedPair("ઝડપી અને પર્યાવરણ\nઅનુકૂળ મુસાફરી", "तेज़ और टिकाऊ\nयात्रा"),
        "Track your train in real-time. Know exactly when the next train arrives and plan your day better." to LocalizedPair(
            "તમારી ટ્રેનને રીઅલ-ટાઇમમાં ટ્રેક કરો. આગામી ટ્રેન ક્યારે આવશે તે જાણીને મુસાફરીનું આયોજન કરો.",
            "अपनी ट्रेन को रीयल-टाइम में ट्रैक करें। अगली ट्रेन कब आएगी यह जानकर अपनी यात्रा की योजना बनाएं।"
        ),
        "Navigate the city with ease. Connect across major corridors with Ahmedabad's world-class metro network." to LocalizedPair(
            "શહેરમાં સરળતાથી મુસાફરી કરો. અમદાવાદના વિશ્વ-સ્તરીય મેટ્રો નેટવર્ક સાથે જોડાઓ.",
            "शहर में आसानी से यात्रा करें। अहमदाबाद के विश्व-स्तरीय मेट्रो नेटवर्क से जुड़ें।"
        ),
        "Skip" to LocalizedPair("છોડો", "छोड़ें"),
        "Next" to LocalizedPair("આગળ", "आगे"),
        "Get Started" to LocalizedPair("શરૂ કરો", "शुरू करें"),

        // Auth & OTP
        "Enter your mobile number to continue" to LocalizedPair("ચાલુ રાખવા માટે તમારો મોબાઇલ નંબર દાખલ કરો", "जारी रखने के लिए अपना मोबाइल नंबर दर्ज करें"),
        "Mobile Number" to LocalizedPair("મોબાઇલ નંબર", "मोबाइल नंबर"),
        "Mobile No Us" to LocalizedPair("મોબાઇલ નંબર", "मोबाइल नंबर"),
        "Send OTP" to LocalizedPair("OTP મોકલો", "OTP भेजें"),
        "Send OTP →" to LocalizedPair("OTP મોકલો →", "OTP भेजें →"),
        "Register" to LocalizedPair("નોંધણી કરો", "रजिस्टर करें"),
        "Create Account" to LocalizedPair("ખાતું બનાવો", "खाता बनाएं"),
        "Full Name" to LocalizedPair("પૂરું નામ", "पूरा नाम"),
        "e.g. Rahul Sharma" to LocalizedPair("દા.ત. રાહુલ શર્મા", "जैसे राहुल शर्मा"),
        "Please enter your full name" to LocalizedPair("કૃપા કરીને તમારું પૂરું નામ દાખલ કરો", "कृपया अपना पूरा नाम दर्ज करें"),
        "Please enter a valid 10-digit mobile number" to LocalizedPair("કૃપા કરીને માન્ય 10-અંકનો મોબાઇલ નંબર દાખલ કરો", "कृपया मान्य 10-अंकों का मोबाइल नंबर दर्ज करें"),
        "Already have an account?" to LocalizedPair("પહેલેથી જ ખાતું છે?", "पहले से खाता है?"),
        "Don’t have an account?" to LocalizedPair("ખાતું નથી?", "खाता नहीं है?"),
        "Don't have an account?" to LocalizedPair("ખાતું નથી?", "खाता नहीं है?"),
        "Log In" to LocalizedPair("લૉગ ઇન", "लॉग इन"),
        "Join the smart way to travel in Ahmedabad" to LocalizedPair("અમદાવાદમાં મુસાફરી કરવાની સ્માર્ટ રીત સાથે જોડાઓ", "अहमदाबाद में यात्रा करने के स्मार्ट तरीके से जुड़ें"),
        "By registering, you agree to our Terms of Service and Privacy Policy." to LocalizedPair(
            "નોંધણી કરીને, તમે અમારી સેવાની શરતો અને ગોપનીયતા નીતિ સાથે સંમત થાઓ છો.",
            "पंजीकरण करके, आप हमारी सेवा की शर्तों और गोपनीयता नीति से सहमत होते हैं।"
        ),
        "Verify OTP" to LocalizedPair("OTP ચકાસો", "OTP सत्यापित करें"),
        "Enter 4-Digit Code" to LocalizedPair("4-અંકનો કોડ દાખલ કરો", "4-अंकों का कोड दर्ज करें"),
        "Verify & Proceed" to LocalizedPair("ચકાસો અને આગળ વધો", "सत्यापित करें और आगे बढ़ें"),
        "Resend OTP" to LocalizedPair("OTP ફરી મોકલો", "OTP पुनः भेजें"),
        "Resend OTP in " to LocalizedPair("OTP ફરી મોકલો ", "OTP पुनः भेजें "),
        "Didn't receive the code?" to LocalizedPair("કોડ મળ્યો નથી?", "कोड प्राप्त नहीं हुआ?"),
        "Please enter a valid 4-digit OTP" to LocalizedPair("કૃપા કરીને માન્ય 4-અંકનો OTP દાખલ કરો", "कृपया मान्य 4-अंकों का OTP दर्ज करें"),
        "Please enter a valid 4-digit OTP code" to LocalizedPair("કૃપા કરીને માન્ય 4-અંકનો OTP કોડ દાખલ કરો", "कृपया मान्य 4-अंकों का OTP कोड दर्ज करें"),
        "Admin Console Login" to LocalizedPair("એડમિન કન્સોલ લૉગિન", "एडमिन कंसोल लॉगिन"),

        // Bottom Navigation (MainActivity + standalone activities)
        "HOME" to LocalizedPair("હોમ", "होम"),
        "Home" to LocalizedPair("હોમ", "होम"),
        "TICKETS" to LocalizedPair("ટિકિટ", "टिकट"),
        "Tickets" to LocalizedPair("ટિકિટ", "टिकट"),
        "MAP" to LocalizedPair("નકશો", "नक्शा"),
        "Map" to LocalizedPair("નકશો", "नक्शा"),
        "PROFILE" to LocalizedPair("પ્રોફાઇલ", "प्रोफ़ाइल"),
        "Profile" to LocalizedPair("પ્રોફાઇલ", "प्रोफ़ाइल"),

        // Home Dashboard
        "Quick Actions" to LocalizedPair("ઝડપી ક્રિયાઓ", "त्वरित क्रियाएं"),
        "Book Ticket" to LocalizedPair("ટિકિટ બુક કરો", "टिकट बुक करें"),
        "My Tickets" to LocalizedPair("મારી ટિકિટો", "मेरे टिकट"),
        "Route Map" to LocalizedPair("રૂટ નકશો", "रूट मैप"),
        "Metro Map" to LocalizedPair("મેટ્રો નકશો", "मेट्रो मैप"),
        "Recent Bookings" to LocalizedPair("તાજેતરની બુકિંગ", "हाल की बुकिंग"),
        "See All" to LocalizedPair("બધું જુઓ", "सभी देखें"),
        "Search Station or Route" to LocalizedPair("સ્ટેશન અથવા રૂટ શોધો", "स्टेशन या रूट खोजें"),
        "Search Trains" to LocalizedPair("ટ્રેનો શોધો", "ट्रेनें खोजें"),
        "Trains" to LocalizedPair("ટ્રેનો", "ट्रेनें"),
        "Unlimited Daily Pass Available" to LocalizedPair("અમર્યાદિત દૈનિક પાસ ઉપલબ્ધ", "असीमित दैनिक पास उपलब्ध"),
        "Get Daily Pass →" to LocalizedPair("દૈનિક પાસ મેળવો →", "दैनिक पास प्राप्त करें →"),
        "Planning multiple trips today? Get the Unlimited Daily Metro Pass for ₹200.00 and skip the ticket lines!" to LocalizedPair(
            "આજે વધુ મુસાફરી કરવાના છો? ₹200.00 માં અનલિમિટેડ દૈનિક મેટ્રો પાસ મેળવો અને લાઇનમાંથી મુક્તિ મેળવો!",
            "आज कई यात्राओं की योजना है? ₹200.00 में अनलिमिटेड दैनिक मेट्रो पास पाएं और कतारों से बचें!"
        ),

        // Tickets & Booking Flow
        "+ Book" to LocalizedPair("+ બુક કરો", "+ बुक करें"),
        "Active Tickets" to LocalizedPair("સક્રિય ટિકિટો", "सक्रिय टिकट"),
        "History" to LocalizedPair("ઇતિહાસ", "इतिहास"),
        "ACTIVE" to LocalizedPair("સક્રિય", "सक्रिय"),
        "EXPIRED" to LocalizedPair("સમાપ્ત", "समाप्त"),
        "No active tickets right now.\nClick '+ Book' to book a new metro ticket!" to LocalizedPair(
            "હાલમાં કોઈ સક્રિય ટિકિટ નથી.\nનવી મેટ્રો ટિકિટ બુક કરવા '+ બુક કરો' પર ક્લિક કરો!",
            "अभी कोई सक्रिय टिकट नहीं है।\nनया मेट्रो टिकट बुक करने के लिए '+ बुक करें' पर क्लिक करें!"
        ),
        "No past trip history found.\nYour completed metro trips will appear here." to LocalizedPair(
            "અગાઉની કોઈ મુસાફરી મળી નથી.\nતમારી પૂર્ણ થયેલી મેટ્રો મુસાફરી અહીં દેખાશે.",
            "पिछली कोई यात्रा नहीं मिली।\nआपकी पूर्ण की गई मेट्रो यात्राएं यहां दिखाई देंगी।"
        ),
        "Book Metro Ticket" to LocalizedPair("મેટ્રો ટિકિટ બુક કરો", "मेट्रो टिकट बुक करें"),
        "Book QR Ticket" to LocalizedPair("QR ટિકિટ બુક કરો", "QR टिकट बुक करें"),
        "SELECT STATIONS" to LocalizedPair("સ્ટેશનો પસંદ કરો", "स्टेशन चुनें"),
        "From Station" to LocalizedPair("કયા સ્ટેશનથી", "कहाँ से (स्टेशन)"),
        "To Station" to LocalizedPair("કયા સ્ટેશન સુધી", "कहाँ तक (स्टेशन)"),
        "FROM" to LocalizedPair("થી", "से"),
        "TO" to LocalizedPair("સુધી", "तक"),
        "TO STATION" to LocalizedPair("ગંતવ્ય સ્ટેશન", "गंतव्य स्टेशन"),
        "START POINT" to LocalizedPair("શરૂઆતનું સ્થળ", "प्रारंभ स्थान"),
        "END POINT" to LocalizedPair("અંતિમ સ્થળ", "अंतिम स्थान"),
        "JOURNEY TYPE" to LocalizedPair("મુસાફરીનો પ્રકાર", "यात्रा का प्रकार"),
        "Single Journey" to LocalizedPair("એક તરફી મુસાફરી", "एक तरफ की यात्रा"),
        "Return Journey" to LocalizedPair("પરત મુસાફરી", "वापसी यात्रा"),
        "DATE OF JOURNEY" to LocalizedPair("મુસાફરીની તારીખ", "यात्रा की तिथि"),
        "DATE & TIME" to LocalizedPair("તારીખ અને સમય", "तिथि और समय"),
        "PASSENGERS" to LocalizedPair("મુસાફરો", "यात्री"),
        "PASSENGER COUNT" to LocalizedPair("મુસાફરોની સંખ્યા", "यात्रियों की संख्या"),
        "PASSENGER" to LocalizedPair("મુસાફર", "यात्री"),
        "Number of Tickets" to LocalizedPair("ટિકિટોની સંખ્યા", "टिकटों की संख्या"),
        "Adults" to LocalizedPair("પુખ્ત", "वयस्क"),
        "Children" to LocalizedPair("બાળકો", "बच्चे"),
        "Age 12+" to LocalizedPair("ઉંમર 12+", "उम्र 12+"),
        "Age 3-12" to LocalizedPair("ઉંમર 3-12", "उम्र 3-12"),
        "FARE ESTIMATE" to LocalizedPair("અંદાજિત ભાડું", "अनुमानित किराया"),
        "FARE SUMMARY" to LocalizedPair("ભાડાની વિગત", "किराया विवरण"),
        "Base Fare" to LocalizedPair("મૂળ ભાડું", "मूल किराया"),
        "Taxes & Fees" to LocalizedPair("કર અને શુલ્ક", "कर और शुल्क"),
        "Convenience Fee" to LocalizedPair("સુવિધા શુલ્ક", "सुविधा शुल्क"),
        "Total Fare" to LocalizedPair("કુલ ભાડું", "कुल किराया"),
        "TOTAL FARE" to LocalizedPair("કુલ ભાડું", "कुल किराया"),
        "Total Amount" to LocalizedPair("કુલ રકમ", "कुल राशि"),
        "Total Payable" to LocalizedPair("ચૂકવવાપાત્ર રકમ", "कुल देय राशि"),
        "BOOKING SUMMARY" to LocalizedPair("બુકિંગ સારાંશ", "बुकिंग सारांश"),
        "Select Payment Method" to LocalizedPair("ચુકવણીની રીત પસંદ કરો", "भुगतान का तरीका चुनें"),
        "PAYMENT METHOD" to LocalizedPair("ચુકવણીની રીત", "भुगतान विधि"),
        "UPI (Google Pay, PhonePe, Paytm)" to LocalizedPair("UPI (Google Pay, PhonePe, Paytm)", "UPI (Google Pay, PhonePe, Paytm)"),
        "Credit / Debit Card" to LocalizedPair("ક્રેડિટ / ડેબિટ કાર્ડ", "क्रेडिट / डेबिट कार्ड"),
        "Net Banking" to LocalizedPair("નેટ બેંકિંગ", "नेट बैंकिंग"),
        "Book Now" to LocalizedPair("હવે બુક કરો", "अभी बुक करें"),
        "Processing Payment..." to LocalizedPair("ચુકવણી પ્રક્રિયા ચાલુ છે...", "भुगतान प्रोसेस हो रहा है..."),
        "Please do not close or navigate away" to LocalizedPair("કૃપા કરીને આ સ્ક્રીન બંધ કરશો નહીં", "कृपया यह स्क्रीन बंद न करें"),
        "By proceeding, you agree to our Terms of Service and Privacy Policy." to LocalizedPair(
            "આગળ વધીને, તમે અમારી સેવાની શરતો અને ગોપનીયતા નીતિ સાથે સંમત થાઓ છો.",
            "आगे बढ़कर, आप हमारी सेवा की शर्तों और गोपनीयता नीति से सहमत होते हैं।"
        ),
        "Ticket Confirmed ✓" to LocalizedPair("ટિકિટ કન્ફર્મ ✓", "टिकट कन्फर्म ✓"),
        "CONFIRMED" to LocalizedPair("કન્ફર્મ", "कन्फर्म"),
        "PAID ✓" to LocalizedPair("ચૂકવેલ ✓", "भुगतान पूर्ण ✓"),
        "Ahmedabad Metro Digital QR Ticket" to LocalizedPair("અમદાવાદ મેટ્રો ડિજિટલ QR ટિકિટ", "अहमदाबाद मेट्रो डिजिटल QR टिकट"),
        "READY FOR TURNSTILE SCAN" to LocalizedPair("ગેટ સ્કેન માટે તૈયાર", "टर्नस्टाइल स्कैन के लिए तैयार"),
        "Scan QR code at Metro automated entry gates" to LocalizedPair("મેટ્રો પ્રવેશ ગેટ પર QR કોડ સ્કેન કરો", "मेट्रो प्रवेश द्वार पर QR कोड स्कैन करें"),
        "Ticket is valid for travel within 2 hours of booking" to LocalizedPair("ટિકિટ બુકિંગના 2 કલાક સુધી માન્ય છે", "टिकट बुकिंग के 2 घंटे के भीतर यात्रा के लिए मान्य है"),
        "Save Ticket" to LocalizedPair("ટિકિટ સાચવો", "टिकट सहेजें"),
        "Return to Home" to LocalizedPair("હોમ પર પાછા જાઓ", "होम पर लौटें"),
        "Daily Pass" to LocalizedPair("દૈનિક પાસ", "दैनिक पास"),
        "ALL METRO LINES • ₹200.00" to LocalizedPair("તમામ મેટ્રો લાઇન • ₹200.00", "सभी मेट्रो लाइनें • ₹200.00"),
        "Verify & Pay ₹200.00" to LocalizedPair("ચકાસો અને ₹200.00 ચૂકવો", "सत्यापित करें और ₹200.00 भुगतान करें"),

        // Map & Stations
        "All" to LocalizedPair("બધા", "सभी"),
        "Blue Line" to LocalizedPair("બ્લુ લાઇન", "ब्लू लाइन"),
        "Red Line" to LocalizedPair("રેડ લાઇન", "रेड लाइन"),
        "Green Line" to LocalizedPair("ગ્રીન લાઇન", "ग्रीन लाइन"),
        "Blue Line (East-West)" to LocalizedPair("બ્લુ લાઇન (પૂર્વ-પશ્ચિમ)", "ब्लू लाइन (पूर्व-पश्चिम)"),
        "Search Metro Station on Map..." to LocalizedPair("નકશા પર મેટ્રો સ્ટેશન શોધો...", "नक्शे पर मेट्रो स्टेशन खोजें..."),
        "Search your saved stations..." to LocalizedPair("તમારા સાચવેલા સ્ટેશનો શોધો...", "अपने सहेजे गए स्टेशन खोजें..."),
        "Nearby Stations" to LocalizedPair("નજીકના સ્ટેશનો", "नज़दीकी स्टेशन"),
        "Saved Stations" to LocalizedPair("સાચવેલા સ્ટેશનો", "सहेजे गए स्टेशन"),
        "Favorites" to LocalizedPair("મનપસંદ", "पसंदीदा"),
        "Recent Searches" to LocalizedPair("તાજેતરની શોધ", "हाल की खोजें"),
        "Live Train Status" to LocalizedPair("લાઇવ ટ્રેન સ્થિતિ", "लाइव ट्रेन स्थिति"),
        "SUGGESTED TRAINS" to LocalizedPair("સૂચવેલ ટ્રેનો", "सुझाई गई ट्रेनें"),
        "ON TIME" to LocalizedPair("સમયસર", "समय पर"),
        "SCHEDULED" to LocalizedPair("સૂચિબદ્ધ", "निर्धारित"),
        "NORMAL FREQUENCY" to LocalizedPair("સામાન્ય આવર્તન", "सामान्य आवृत्ति"),
        "Book ›" to LocalizedPair("બુક ›", "बुक ›"),
        "Work" to LocalizedPair("કામનું સ્થળ", "कार्यस्थल"),
        "Change" to LocalizedPair("બદલો", "बदलें"),
        "Edit" to LocalizedPair("સંપાદિત કરો", "संपादित करें"),

        // Profile Screen
        "My Profile" to LocalizedPair("મારી પ્રોફાઇલ", "मेरी प्रोफ़ाइल"),
        "Trip History" to LocalizedPair("મુસાફરી ઇતિહાસ", "यात्रा इतिहास"),
        "Pass & Offers" to LocalizedPair("પાસ અને ઑફર્સ", "पास और ऑफ़र"),
        "Settings" to LocalizedPair("સેટિંગ્સ", "सेटिंग्स"),
        "Help & Support" to LocalizedPair("મદદ અને સહાય", "सहायता और समर्थन"),
        "Admin Panel" to LocalizedPair("એડમિન પેનલ", "एडमिन पैनल"),
        "Logout" to LocalizedPair("લૉગ આઉટ", "लॉग आउट"),
        "Sign Out" to LocalizedPair("સાઇન આઉટ", "साइन आउट"),

        // Settings Screen
        "ACCOUNT" to LocalizedPair("ખાતું", "खाता"),
        "Profile Information" to LocalizedPair("પ્રોફાઇલ માહિતી", "प्रोफ़ाइल जानकारी"),
        "Name, and phone number" to LocalizedPair("નામ અને ફોન નંબર", "नाम और फ़ोन नंबर"),
        "NOTIFICATIONS" to LocalizedPair("સૂચનાઓ", "सूचनाएं"),
        "Notifications" to LocalizedPair("સૂચનાઓ", "सूचनाएं"),
        "Push Notifications" to LocalizedPair("પુશ સૂચનાઓ", "पुश सूचनाएं"),
        "Real-time alerts for delays" to LocalizedPair("વિલંબ માટે તાત્કાલિક ચેતવણી", "देरी के लिए रीयल-टाइम अलर्ट"),
        "SMS Alerts" to LocalizedPair("SMS ચેતવણીઓ", "SMS अलर्ट"),
        "Weekly usage summaries" to LocalizedPair("સાપ્તાહિક મુસાફરી સારાંશ", "साप्ताहिक उपयोग सारांश"),
        "PRIVACY" to LocalizedPair("ગોપનીયતા", "गोपनीयता"),
        "Location Services" to LocalizedPair("લોકેશન સેવાઓ", "लोकेशन सेवाएं"),
        "Nearby stations and map access" to LocalizedPair("નજીકના સ્ટેશનો અને નકશાની ઍક્સેસ", "नज़दीकी स्टेशन और मैप एक्सेस"),
        "Always" to LocalizedPair("હંમેશા", "हमेशा"),
        "While Using the App" to LocalizedPair("એપ વાપરતી વખતે", "ऐप उपयोग करते समय"),
        "Never" to LocalizedPair("ક્યારેય નહીં", "कभी नहीं"),
        "GPS Off" to LocalizedPair("GPS બંધ", "GPS बंद"),
        "GENERAL" to LocalizedPair("સામાન્ય", "सामान्य"),
        "Language" to LocalizedPair("ભાષા", "भाषा"),
        "Theme" to LocalizedPair("થીમ", "थीम"),

        // Notifications & Help Screens
        "Mark all read" to LocalizedPair("બધું વાંચેલ ચિહ્નિત કરો", "सभी को पढ़ा हुआ चिह्नित करें"),
        "Alerts" to LocalizedPair("ચેતવણીઓ", "अलर्ट"),
        "Offers" to LocalizedPair("ઑફર્સ", "ऑफ़र"),
        "Clear All" to LocalizedPair("બધું સાફ કરો", "सभी साफ़ करें"),
        "Clear All Notifications" to LocalizedPair("તમામ સૂચનાઓ સાફ કરો", "सभी सूचनाएं साफ़ करें"),
        "No notifications right now 🎉" to LocalizedPair("હાલમાં કોઈ સૂચના નથી 🎉", "अभी कोई सूचना नहीं है 🎉"),
        "Dismiss" to LocalizedPair("કાઢી નાખો", "हटाएं"),
        "View Ticket →" to LocalizedPair("ટિકિટ જુઓ →", "टिकट देखें →"),
        "View Details →" to LocalizedPair("વિગતો જુઓ →", "विवरण देखें →"),
        "Service Alerts" to LocalizedPair("સેવા ચેતવણીઓ", "सेवा अलर्ट"),
        "Station Facility Update" to LocalizedPair("સ્ટેશન સુવિધા અપડેટ", "स्टेशन सुविधा अपडेट"),
        "STATION FACILITY UPDATE" to LocalizedPair("સ્ટેશન સુવિધા અપડેટ", "स्टेशन सुविधा अपडेट"),
        "FREQUENTLY ASKED" to LocalizedPair("વારંવાર પૂછાતા પ્રશ્નો", "अक्सर पूछे जाने वाले प्रश्न"),
        "General FAQs" to LocalizedPair("સામાન્ય પ્રશ્નો", "सामान्य प्रश्न"),
        "Quick answers to common questions" to LocalizedPair("સામાન્ય પ્રશ્નોના ઝડપી જવાબો", "सामान्य प्रश्नों के त्वरित उत्तर"),
        "Search help topics..." to LocalizedPair("મદદ વિષયો શોધો...", "सहायता विषय खोजें..."),
        "CONTACT US" to LocalizedPair("અમારો સંપર્ક કરો", "हमसे संपर्क करें"),
        "Chat with Support" to LocalizedPair("સહાય સાથે ચેટ કરો", "सहायता टीम से चैट करें"),
        "Typical response time: 5 mins" to LocalizedPair("સામાન્ય પ્રતિસાદ સમય: 5 મિનિટ", "अनुमानित प्रतिक्रिया समय: 5 मिनट"),
        "REPORTING" to LocalizedPair("રિપોર્ટિંગ", "रिपोर्टिंग"),
        "Technical Problems" to LocalizedPair("તકનીકી સમસ્યાઓ", "तकनीकी समस्याएं"),
        "App bugs or performance issues" to LocalizedPair("એપ બગ અથવા પ્રદર્શન સમસ્યાઓ", "ऐप बग या प्रदर्शन समस्याएं"),
        "Help us improve our service" to LocalizedPair("અમારી સેવા સુધારવામાં મદદ કરો", "हमारी सेवा बेहतर बनाने में मदद करें"),
        "Send Feedback" to LocalizedPair("પ્રતિસાદ મોકલો", "प्रतिक्रिया भेजें"),
        "LEGAL" to LocalizedPair("કાનૂની", "कानूनी"),
        "Terms of Service" to LocalizedPair("સેવાની શરતો", "सेवा की शर्तें"),
        "Usage rules and agreements" to LocalizedPair("વપરાશ નિયમો અને કરાર", "उपयोग नियम और समझौते"),
        "Privacy Policy" to LocalizedPair("ગોપનીયતા નીતિ", "गोपनीयता नीति"),
        "How we handle your data" to LocalizedPair("અમે તમારો ડેટા કેવી રીતે સંભાળીએ છીએ", "हम आपका डेटा कैसे संभालते हैं")
    )

    fun getSelectedLanguage(context: Context): String {
        return MetroDatabaseHelper.getInstance(context)
            .getPassengerPref(MetroDatabaseHelper.PREF_LANGUAGE, "English (US)")
    }

    fun getLangCode(context: Context): Lang {
        val selected = getSelectedLanguage(context)
        return when {
            selected.contains("Gujarati", ignoreCase = true) || selected.contains("ગુજરાતી") -> Lang.GU
            selected.contains("Hindi", ignoreCase = true) || selected.contains("हिन्दी") -> Lang.HI
            selected.contains("English (IN)", ignoreCase = true) -> Lang.EN_IN
            else -> Lang.EN_US
        }
    }

    fun shouldManageActivity(activity: Activity): Boolean {
        val pkg = activity::class.java.name
        if (pkg.startsWith("com.example.m1.admin.")) return false
        if (activity is SplashActivity) return false
        if (activity is NotificationsActivity) {
            val audience = activity.intent?.getStringExtra(NotificationsActivity.EXTRA_AUDIENCE)
            if (audience == "ADMIN") return false
        }
        return true
    }

    fun applyLocaleSetting(context: Context) {
        val locale = when (getLangCode(context)) {
            Lang.GU -> Locale("gu", "IN")
            Lang.HI -> Locale("hi", "IN")
            Lang.EN_IN -> Locale("en", "IN")
            Lang.EN_US -> Locale.US
        }
        Locale.setDefault(locale)
    }

    fun applyLanguage(activity: Activity) {
        if (!shouldManageActivity(activity)) return
        applyLocaleSetting(activity)
        val root = activity.findViewById<View>(android.R.id.content) ?: return
        val lang = getLangCode(activity)
        traverseAndTranslate(root, lang)
    }

    fun applyLanguage(context: Context, root: View?) {
        root ?: return
        applyLocaleSetting(context)
        val lang = getLangCode(context)
        traverseAndTranslate(root, lang)
    }

    fun localizeString(context: Context, rawText: String): String {
        return translateText(rawText, getLangCode(context))
    }

    private fun traverseAndTranslate(view: View, lang: Lang) {
        if (view is TextView && view.id != R.id.tv_selected_language) {
            translateTextView(view, lang)
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                traverseAndTranslate(view.getChildAt(i), lang)
            }
        }
    }

    private fun translateTextView(tv: TextView, lang: Lang) {
        val snap = snapshots.getOrPut(tv) { TextSnapshot() }

        // Translate hints cleanly for both EditText and TextView
        val currentHint = tv.hint?.toString()
        if (!currentHint.isNullOrEmpty()) {
            if (snap.originalHint == null || currentHint != snap.lastAppliedHint) {
                snap.originalHint = currentHint
            }
            val sourceHint = snap.originalHint ?: currentHint
            val translatedHint = translateText(sourceHint, lang)
            if (translatedHint != currentHint) {
                snap.lastAppliedHint = translatedHint
                tv.hint = translatedHint
            } else if (lang == Lang.EN_US || lang == Lang.EN_IN) {
                snap.lastAppliedHint = sourceHint
                if (tv.hint?.toString() != sourceHint) tv.hint = sourceHint
            }
        }

        // Never overwrite user-entered text inside an EditText
        if (tv is EditText) return

        val currentText = tv.text?.toString() ?: return
        if (currentText.isEmpty()) return

        if (snap.originalText == null || currentText != snap.lastAppliedText) {
            snap.originalText = currentText
        }

        val sourceText = snap.originalText ?: currentText
        val translatedText = translateText(sourceText, lang)
        snap.lastAppliedText = translatedText
        if (currentText != translatedText) {
            tv.text = translatedText
        }
    }

    private fun translateText(raw: String, lang: Lang): String {
        if (lang == Lang.EN_US || lang == Lang.EN_IN) {
            return raw
        }

        val normalized = raw.replace("\r\n", "\n")
        val trimmed = normalized.trim()

        // 1. Direct exact lookup
        TRANSLATIONS[trimmed]?.let { pair ->
            val translated = if (lang == Lang.GU) pair.gu else pair.hi
            return preserveOuterWhitespace(normalized, translated)
        }

        // 2. Dynamic prefix/pattern translations
        return when {
            trimmed.startsWith("Hello, ") -> {
                val name = trimmed.removePrefix("Hello, ")
                val prefix = if (lang == Lang.GU) "નમસ્તે, " else "नमस्ते, "
                preserveOuterWhitespace(normalized, "$prefix$name")
            }
            trimmed.startsWith("Sent to ") -> {
                val rest = trimmed.removePrefix("Sent to ")
                val out = if (lang == Lang.GU) "$rest પર મોકલ્યો" else "$rest पर भेजा गया"
                preserveOuterWhitespace(normalized, out)
            }
            trimmed.startsWith("Ticket ID: ") -> {
                val id = trimmed.removePrefix("Ticket ID: ")
                val prefix = if (lang == Lang.GU) "ટિકિટ ID: " else "टिकट ID: "
                preserveOuterWhitespace(normalized, "$prefix$id")
            }
            trimmed.startsWith("ID: ") -> {
                val id = trimmed.removePrefix("ID: ")
                val prefix = if (lang == Lang.GU) "ટિકિટ ID: " else "टिकट ID: "
                preserveOuterWhitespace(normalized, "$prefix$id")
            }
            trimmed.startsWith("Base Fare (") && trimmed.endsWith(")") -> {
                val inner = trimmed.removePrefix("Base Fare (").removeSuffix(")")
                val localizedInner = inner
                    .replace("Passengers", if (lang == Lang.GU) "મુસાફરો" else "यात्री")
                    .replace("Passenger", if (lang == Lang.GU) "મુસાફર" else "यात्री")
                    .replace("Adult", if (lang == Lang.GU) "પુખ્ત" else "वयस्क")
                    .replace("(Return)", if (lang == Lang.GU) "(પરત)" else "(वापसी)")
                val label = if (lang == Lang.GU) "મૂળ ભાડું" else "मूल किराया"
                "$label ($localizedInner)"
            }
            trimmed.startsWith("Pay ") && trimmed.contains("₹") -> {
                val amount = trimmed.removePrefix("Pay ").removeSuffix(" Now").removeSuffix(" ✓").trim()
                val check = if (trimmed.endsWith("✓")) " ✓" else ""
                if (lang == Lang.GU) "$amount ચૂકવો$check" else "$amount भुगतान करें$check"
            }
            trimmed.startsWith("Verify & Pay ") -> {
                val amount = trimmed.removePrefix("Verify & Pay ").trim()
                if (lang == Lang.GU) "ચકાસો અને $amount ચૂકવો" else "सत्यापित करें और $amount भुगतान करें"
            }
            trimmed.contains("Pass.") -> {
                val out = trimmed.replace("Pass.", if (lang == Lang.GU) "મુસાફર" else "यात्री")
                preserveOuterWhitespace(normalized, out)
            }
            else -> raw
        }
    }

    private fun preserveOuterWhitespace(original: String, replacement: String): String {
        val leading = original.takeWhile { it.isWhitespace() }
        val trailing = original.takeLastWhile { it.isWhitespace() }
        return "$leading$replacement$trailing"
    }
}
