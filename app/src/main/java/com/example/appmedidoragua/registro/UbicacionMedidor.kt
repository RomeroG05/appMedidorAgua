package com.example.appmedidoragua.registro

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat

enum class EstadoUbicacion { BUSCANDO, DISPONIBLE, SIN_PERMISO, DESACTIVADA, SIN_SENAL }

/** Solo se activa mientras el formulario está en primer plano. Nunca inventa coordenadas. */
class UbicacionMedidor(context: Context, private val onChange: (EstadoUbicacion, Location?) -> Unit) {
    private val context = context.applicationContext
    private val manager = context.getSystemService(LocationManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var active = false
    private var startedAt = 0L
    private var lastLocation: Location? = null

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (!active || !esReciente(location)) return
            lastLocation = Location(location)
            onChange(EstadoUbicacion.DISPONIBLE, lastLocation)
        }
        override fun onProviderDisabled(provider: String) {
            if (active) iniciar()
        }
        override fun onProviderEnabled(provider: String) {
            if (active) iniciar()
        }
    }

    private val check = object : Runnable {
        override fun run() {
            if (!active) return
            if (!tienePermiso()) {
                detener()
                onChange(EstadoUbicacion.SIN_PERMISO, null)
                return
            }
            if (!manager.isLocationEnabled) {
                detener()
                onChange(EstadoUbicacion.DESACTIVADA, null)
                return
            }
            if (ubicacionActual() == null && SystemClock.elapsedRealtime() - startedAt >= 30_000) {
                detener()
                onChange(EstadoUbicacion.SIN_SENAL, null)
                return
            }
            handler.postDelayed(this, 1_000)
        }
    }

    fun tienePermiso(): Boolean = concedido(Manifest.permission.ACCESS_FINE_LOCATION) ||
        concedido(Manifest.permission.ACCESS_COARSE_LOCATION)

    private fun concedido(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun ubicacionActual(): Location? = lastLocation?.takeIf { tienePermiso() && manager.isLocationEnabled && esReciente(it) }

    @android.annotation.SuppressLint("MissingPermission") // Se verifica el permiso y se captura su revocación.
    fun iniciar() {
        detener()
        if (!tienePermiso()) {
            onChange(EstadoUbicacion.SIN_PERMISO, null)
            return
        }
        if (!manager.isLocationEnabled) {
            onChange(EstadoUbicacion.DESACTIVADA, null)
            return
        }
        val candidates = if (concedido(Manifest.permission.ACCESS_FINE_LOCATION)) {
            listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.FUSED_PROVIDER)
        } else {
            listOf(LocationManager.NETWORK_PROVIDER, LocationManager.FUSED_PROVIDER)
        }
        try {
            val providers = candidates.filter { it in manager.allProviders && manager.isProviderEnabled(it) }
            if (providers.isEmpty()) {
                onChange(EstadoUbicacion.DESACTIVADA, null)
                return
            }
            active = true
            startedAt = SystemClock.elapsedRealtime()
            onChange(EstadoUbicacion.BUSCANDO, null)
            providers.forEach { provider ->
                manager.requestLocationUpdates(provider, 5_000L, 0f, listener, Looper.getMainLooper())
            }
            handler.postDelayed(check, 1_000)
        } catch (_: SecurityException) {
            detener()
            onChange(EstadoUbicacion.SIN_PERMISO, null)
        } catch (_: IllegalArgumentException) {
            detener()
            onChange(EstadoUbicacion.SIN_SENAL, null)
        }
    }

    fun detener() {
        active = false
        handler.removeCallbacks(check)
        try {
            manager.removeUpdates(listener)
        } catch (_: SecurityException) {
            // El permiso puede revocarse mientras se cierra el formulario.
        }
        lastLocation = null
    }

    private fun esReciente(location: Location): Boolean {
        val age = SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos
        return age in 0..60_000_000_000L &&
            location.latitude.isFinite() && location.latitude in -90.0..90.0 &&
            location.longitude.isFinite() && location.longitude in -180.0..180.0
    }
}
