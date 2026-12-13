package com.moontir.app.ui.theme

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Ambang batas sensor cahaya (satuan Lux) dengan mekanisme histeresis untuk mencegah layar berkedip-kedip
 * (flicker) saat intensitas cahaya ruangan berada tepat di ambang batas:
 * - Ruangan redup (< 20 lux) -> beralih ke Tema Gelap (Dark Mode).
 * - Ruangan terang (> 35 lux) -> beralih ke Tema Terang (Light Mode).
 * - Zona penyangga (20–35 lux) -> mempertahankan tema yang sedang aktif.
 */
const val AMBIENT_DARK_THRESHOLD_LUX = 20f
const val AMBIENT_LIGHT_THRESHOLD_LUX = 35f
const val AMBIENT_INITIAL_THRESHOLD_LUX = 25f

// Data hasil pembacaan sensor cahaya: ketersediaan sensor, nilai lux terakhir, dan status gelap/terang
data class AmbientLightReading(
    val hasSensor: Boolean,
    val lux: Float?,
    val isDark: Boolean?
)

/**
 * Menentukan apakah tema gelap harus aktif berdasarkan pembacaan lux terbaru dan status tema sebelumnya.
 */
fun resolveAmbientDarkTheme(lux: Float, currentlyDark: Boolean?): Boolean {
    return when {
        lux < AMBIENT_DARK_THRESHOLD_LUX -> true
        lux > AMBIENT_LIGHT_THRESHOLD_LUX -> false
        currentlyDark != null -> currentlyDark
        else -> lux < AMBIENT_INITIAL_THRESHOLD_LUX
    }
}

/**
 * Observer sensor cahaya (Sensor.TYPE_LIGHT) yang sadar akan siklus hidup Activity (Lifecycle-aware).
 * Listener sensor hanya didaftarkan ketika mode "auto" aktif dan layar sedang RESUMED,
 * serta otomatis dilepas saat ON_PAUSE / dispose agar tidak menguras baterai di latar belakang.
 */
@Composable
fun rememberAmbientLightState(enabled: Boolean): AmbientLightReading {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    val lightSensor = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
    }

    var luxValue by remember { mutableStateOf<Float?>(null) }
    var darkBySensor by remember { mutableStateOf<Boolean?>(null) }

    DisposableEffect(enabled, lightSensor, lifecycleOwner) {
        if (!enabled || sensorManager == null || lightSensor == null) {
            return@DisposableEffect onDispose {}
        }

        // Listener membaca perubahan nilai lux dari sensor cahaya perangkat
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val rawLux = event?.values?.firstOrNull() ?: return
                if (rawLux.isNaN() || rawLux < 0f) return
                luxValue = rawLux
                darkBySensor = resolveAmbientDarkTheme(rawLux, darkBySensor)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        var isRegistered = false
        // Mendaftarkan listener hanya saat belum terdaftar agar tidak boros baterai
        fun registerSensor() {
            if (!isRegistered) {
                isRegistered = sensorManager.registerListener(
                    listener,
                    lightSensor,
                    SensorManager.SENSOR_DELAY_UI
                )
            }
        }

        // Melepas listener saat aplikasi dijeda atau Composable keluar dari komposisi
        fun unregisterSensor() {
            if (isRegistered) {
                sensorManager.unregisterListener(listener)
                isRegistered = false
            }
        }

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            registerSensor()
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> registerSensor()
                Lifecycle.Event.ON_PAUSE -> unregisterSensor()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregisterSensor()
        }
    }

    return AmbientLightReading(
        hasSensor = lightSensor != null,
        lux = luxValue,
        isDark = darkBySensor
    )
}
