package com.moontir.app.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address as AndroidAddress
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

// Representasi hasil pengambilan lokasi GPS perangkat agar UI bisa membedakan sukses, izin ditolak, GPS mati, atau gagal fix
sealed class LocationFetchResult {
    data class Success(val latitude: Double, val longitude: Double) : LocationFetchResult()
    data object PermissionDenied : LocationFetchResult()
    data object LocationDisabled : LocationFetchResult()
    data class Error(val reason: String) : LocationFetchResult()
}

// Mengecek apakah aplikasi sudah diberi izin lokasi akurat (FINE) maupun perkiraan (COARSE)
fun hasLocationPermission(context: Context): Boolean {
    val fineGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fineGranted || coarseGranted
}

// Mengecek apakah sakelar Layanan Lokasi / GPS sistem di HP pengguna sedang aktif
fun isDeviceLocationEnabled(context: Context): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    return try {
        LocationManagerCompat.isLocationEnabled(lm)
    } catch (_: Throwable) {
        // Fallback pengecekan manual jika LocationManagerCompat melempar exception di perangkat tertentu
        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }
}

/**
 * Mengambil koordinat GPS real-time milik pengguna melalui 3 lapisan prioritas:
 * 1. Google Play Services FusedLocationProviderClient (akurasi tinggi, timeout 7 detik).
 * 2. Sensor bawaan Android LocationManager (GPS_PROVIDER lalu NETWORK_PROVIDER, timeout 5.5 detik) — tetap jalan meski tanpa Play Services.
 * 3. Lokasi terakhir tersimpan (last-known cache) dari Fused maupun LocationManager, dipilih berdasarkan timestamp terbaru.
 */
@SuppressLint("MissingPermission")
suspend fun fetchCurrentDeviceLocation(context: Context): LocationFetchResult {
    // Langkah 0: Pastikan izin lokasi & status GPS aktif sebelum membaca sensor
    if (!hasLocationPermission(context)) {
        return LocationFetchResult.PermissionDenied
    }
    if (!isDeviceLocationEnabled(context)) {
        return LocationFetchResult.LocationDisabled
    }

    // Tahap 1: Minta fix GPS segar lewat FusedLocationProviderClient (menggabungkan GPS, Wi-Fi, & menara seluler)
    val fusedCurrent = withTimeoutOrNull(7000L) {
        requestFusedCurrentLocation(context)
    }
    if (fusedCurrent != null) {
        return LocationFetchResult.Success(fusedCurrent.latitude, fusedCurrent.longitude)
    }

    // Tahap 2: Jika Fused gagal/timeout (misal di emulator atau HP tanpa Play Services), baca langsung dari LocationManager
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (locationManager != null) {
        val providers = buildList {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
        }
        for (provider in providers) {
            val directFix = withTimeoutOrNull(5500L) {
                requestLocationManagerCurrentFix(context, locationManager, provider)
            }
            if (directFix != null) {
                return LocationFetchResult.Success(directFix.latitude, directFix.longitude)
            }
        }
    }

    // Tahap 3: Jika pembacaan langsung masih belum mendapat sinyal, kumpulkan seluruh lokasi terakhir tersimpan dan pilih yang paling baru
    val candidates = mutableListOf<Location>()
    val fusedLast = withTimeoutOrNull(2500L) {
        requestFusedLastLocation(context)
    }
    if (fusedLast != null) candidates.add(fusedLast)

    if (locationManager != null) {
        listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).forEach { provider ->
            try {
                locationManager.getLastKnownLocation(provider)?.let { candidates.add(it) }
            } catch (_: Throwable) {}
        }
    }

    // maxByOrNull { it.time } memilih kandidat koordinat dengan waktu pengambilan (timestamp) paling mutakhir
    val best = candidates.maxByOrNull { it.time }
    if (best != null) {
        return LocationFetchResult.Success(best.latitude, best.longitude)
    }

    return LocationFetchResult.Error("No GPS fix available")
}

// Mengubah API callback Task Google Play Services menjadi suspend function dengan pembatalan otomatis (CancellationTokenSource)
@SuppressLint("MissingPermission")
private suspend fun requestFusedCurrentLocation(context: Context): Location? =
    suspendCancellableCoroutine { cont ->
        val tokenSource = CancellationTokenSource()
        // Jika coroutine dibatalkan karena timeout, batalkan juga permintaan ke sensor GPS agar tidak boros baterai
        cont.invokeOnCancellation { tokenSource.cancel() }
        try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            // Gunakan PRIORITY_HIGH_ACCURACY jika izin FINE diberikan; jika hanya COARSE gunakan BALANCED
            val priority = if (
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            ) {
                Priority.PRIORITY_HIGH_ACCURACY
            } else {
                Priority.PRIORITY_BALANCED_POWER_ACCURACY
            }
            client.getCurrentLocation(priority, tokenSource.token)
                .addOnSuccessListener { location ->
                    if (cont.isActive) cont.resume(location)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
                .addOnCanceledListener {
                    if (cont.isActive) cont.resume(null)
                }
        } catch (_: Throwable) {
            if (cont.isActive) cont.resume(null)
        }
    }

@SuppressLint("MissingPermission")
private suspend fun requestFusedLastLocation(context: Context): Location? =
    suspendCancellableCoroutine { cont ->
        try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            client.lastLocation
                .addOnSuccessListener { location ->
                    if (cont.isActive) cont.resume(location)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        } catch (_: Throwable) {
            if (cont.isActive) cont.resume(null)
        }
    }

@SuppressLint("MissingPermission")
private suspend fun requestLocationManagerCurrentFix(
    context: Context,
    locationManager: LocationManager,
    provider: String
): Location? = suspendCancellableCoroutine { cont ->
    val signal = CancellationSignal()
    cont.invokeOnCancellation { signal.cancel() }
    try {
        LocationManagerCompat.getCurrentLocation(
            locationManager,
            provider,
            signal,
            ContextCompat.getMainExecutor(context)
        ) { location ->
            if (cont.isActive) cont.resume(location)
        }
    } catch (_: Throwable) {
        if (cont.isActive) cont.resume(null)
    }
}

/**
 * Menggunakan Android Geocoder bawaan sebagai cadangan reverse-geocoding (lat/lon -> teks alamat)
 * apabila server OpenStreetMap Nominatim sedang tidak dapat dijangkau.
 * Menangani perbedaan API Android 13+ (asinkron via GeocodeListener) dan Android versi lama (sinkron).
 */
suspend fun androidGeocoderReverseLookup(context: Context, lat: Double, lon: Double): String? =
    withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses: List<AndroidAddress>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Android 13 (API 33) ke atas mewajibkan callback asinkron agar tidak memblokir thread
                withTimeoutOrNull(4000L) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                            override fun onGeocode(results: MutableList<AndroidAddress>) {
                                if (cont.isActive) cont.resume(results)
                            }

                            override fun onError(errorMessage: String?) {
                                if (cont.isActive) cont.resume(null)
                            }
                        })
                    }
                }
            } else {
                // Android 12 ke bawah masih memakai pemanggilan sinkron pada thread IO
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lon, 1)
            }
            val first = addresses?.firstOrNull() ?: return@withContext null
            val line = first.getAddressLine(0)
            if (!line.isNullOrBlank()) {
                line
            } else {
                // Jika baris alamat lengkap kosong, rangkai nama jalan, kelurahan, kota, dan provinsi
                listOfNotNull(first.thoroughfare, first.subLocality, first.locality, first.adminArea)
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                    .takeIf { it.isNotBlank() }
            }
        } catch (_: Throwable) {
            null
        }
    }
