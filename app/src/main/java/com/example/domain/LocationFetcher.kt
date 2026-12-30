package com.example.domain

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

sealed interface LocationFetchResult {
    data class Success(val addressOrCoords: String) : LocationFetchResult
    data object PermissionDenied : LocationFetchResult
    data object GpsDisabled : LocationFetchResult
    data object Failed : LocationFetchResult
}

/**
 * Fetches current device GPS coordinates via Play Services FusedLocationProviderClient
 * and reverse-geocodes them via OpenStreetMap Nominatim.
 * Falls back cleanly to formatted lat/lon coordinates if reverse-geocoding fails.
 */
object LocationFetcher {

    private const val LOCATION_TIMEOUT_MS = 10_000L
    private const val USER_AGENT = "LoadWageAndroidApp/1.0"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .callTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    fun hasLocationPermission(context: Context): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fineGranted || coarseGranted
    }

    fun isLocationEnabled(context: Context): Boolean {
        val manager = context.getSystemService(LocationManager::class.java) ?: return false
        return LocationManagerCompat.isLocationEnabled(manager)
    }

    suspend fun fetchReadableLocation(context: Context): LocationFetchResult {
        val appContext = context.applicationContext
        if (!hasLocationPermission(appContext)) {
            return LocationFetchResult.PermissionDenied
        }
        if (!isLocationEnabled(appContext)) {
            return LocationFetchResult.GpsDisabled
        }

        val location = fetchCurrentOrLastLocation(appContext)
            ?: return LocationFetchResult.Failed

        val lat = location.latitude
        val lon = location.longitude
        val fallbackCoords = String.format(Locale.US, "%.5f, %.5f", lat, lon)
        val address = reverseGeocodeNominatim(lat, lon)
        return LocationFetchResult.Success(address?.takeIf { it.isNotBlank() } ?: fallbackCoords)
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchCurrentOrLastLocation(context: Context): Location? {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val priority = if (hasFine) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        val current = withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
            val tokenSource = CancellationTokenSource()
            suspendCancellableCoroutine<Location?> { cont ->
                cont.invokeOnCancellation { tokenSource.cancel() }
                client.getCurrentLocation(priority, tokenSource.token)
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
                    .addOnCanceledListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }
        }
        if (current != null) return current

        return withTimeoutOrNull(3_000L) {
            suspendCancellableCoroutine<Location?> { cont ->
                client.lastLocation
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }
        }
    }

    private suspend fun reverseGeocodeNominatim(lat: Double, lon: Double): String? =
        withContext(Dispatchers.IO) {
            try {
                val url = String.format(
                    Locale.US,
                    "https://nominatim.openstreetmap.org/reverse?format=json&lat=%.6f&lon=%.6f&zoom=16&addressdetails=1",
                    lat,
                    lon,
                )
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) return@withContext null
                    parseShortAddress(body)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }

    internal fun parseShortAddress(jsonBody: String): String? {
        val root = JSONObject(jsonBody)
        val addr = root.optJSONObject("address")
        if (addr != null) {
            val road = listOf(
                addr.optString("road"),
                addr.optString("neighbourhood"),
                addr.optString("suburb"),
                addr.optString("village"),
            ).firstOrNull { it.isNotBlank() }.orEmpty()

            val locality = listOf(
                addr.optString("suburb"),
                addr.optString("city_district"),
                addr.optString("town"),
                addr.optString("city"),
                addr.optString("county"),
            ).firstOrNull { it.isNotBlank() && !it.equals(road, ignoreCase = true) }.orEmpty()

            val state = addr.optString("state").takeIf {
                it.isNotBlank() &&
                    !it.equals(road, ignoreCase = true) &&
                    !it.equals(locality, ignoreCase = true)
            }.orEmpty()

            val parts = listOf(road, locality, state).filter { it.isNotBlank() }
            if (parts.isNotEmpty()) {
                return parts.joinToString(", ").take(120)
            }
        }

        val display = root.optString("display_name")
        return display.takeIf { it.isNotBlank() }
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.take(3)
            ?.joinToString(", ")
            ?.take(120)
    }
}
