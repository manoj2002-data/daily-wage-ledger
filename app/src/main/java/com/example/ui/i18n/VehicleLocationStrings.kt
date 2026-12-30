package com.example.ui.i18n

data class VehicleLocationStrings(
    val vehicleNoLabel: String,
    val vehicleNoColumn: String,
    val vehicleNoPlaceholder: String,
    val fetchLocation: String,
    val fetchingLocation: String,
    val gpsDisabledError: String,
    val locationPermissionDenied: String,
    val locationFetchFailed: String,
)

private val vehicleLocationEn = VehicleLocationStrings(
    vehicleNoLabel = "Vehicle No.",
    vehicleNoColumn = "VEHICLE NO.",
    vehicleNoPlaceholder = "e.g., MH 12 AB 1234",
    fetchLocation = "Fetch Location",
    fetchingLocation = "Fetching...",
    gpsDisabledError = "GPS is turned off. Turn on Location and try again.",
    locationPermissionDenied = "Location permission denied. Allow access to fetch address.",
    locationFetchFailed = "Could not get GPS location. Try again or type manually.",
)

private val vehicleLocationHi = VehicleLocationStrings(
    vehicleNoLabel = "गाड़ी नंबर",
    vehicleNoColumn = "गाड़ी नंबर",
    vehicleNoPlaceholder = "जैसे, MH 12 AB 1234",
    fetchLocation = "लोकेशन लें",
    fetchingLocation = "खोज रहे हैं...",
    gpsDisabledError = "GPS बंद है। कृपया लोकेशन चालू करें और दोबारा कोशिश करें।",
    locationPermissionDenied = "लोकेशन की अनुमति नहीं मिली। पता लेने के लिए अनुमति दें।",
    locationFetchFailed = "GPS लोकेशन नहीं मिली। दोबारा कोशिश करें या हाथ से लिखें।",
)

private val vehicleLocationMr = VehicleLocationStrings(
    vehicleNoLabel = "गाडी नंबर",
    vehicleNoColumn = "गाडी नंबर",
    vehicleNoPlaceholder = "उदा., MH 12 AB 1234",
    fetchLocation = "लोकेशन घ्या",
    fetchingLocation = "शोधत आहे...",
    gpsDisabledError = "GPS बंद आहे. कृपया लोकेशन चालू करून पुन्हा प्रयत्न करा.",
    locationPermissionDenied = "लोकेशनची परवानगी नाकारली. पत्ता घेण्यासाठी परवानगी द्या.",
    locationFetchFailed = "GPS लोकेशन मिळाली नाही. पुन्हा प्रयत्न करा किंवा स्वतः लिहा.",
)

fun vehicleLocationStringsFor(language: AppLanguage): VehicleLocationStrings = when (language) {
    AppLanguage.EN -> vehicleLocationEn
    AppLanguage.HI -> vehicleLocationHi
    AppLanguage.MR -> vehicleLocationMr
}
