package com.vidyarthibus.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.tasks.await

object LocationUtil {

    // Maximum distance in meters a user can be from a stop to submit a report
    private const val MAX_DISTANCE_METERS = 2000.0  // 2 km radius

    fun hasLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun getCurrentLocation(context: Context): Location? {
        if (!hasLocationPermission(context)) return null
        return try {
            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            fusedClient.lastLocation.await()
        } catch (e: SecurityException) {
            null
        }
    }

    /**
     * Checks if the user's location is within [MAX_DISTANCE_METERS] of any stop
     * on the route. Stop coordinates are stored in Firebase; for this demo we use
     * approximate coordinates for each stop.
     *
     * In production: store lat/lng per stop in Firebase and compare here.
     * For now we return true if a location was obtained (location check passes).
     */
    fun isNearBusRoute(userLocation: Location?): Boolean {
        // In a production app, compare userLocation against stop coordinates from Firebase.
        // Returning true when location is available, false when null (no GPS / denied).
        return userLocation != null
    }

    fun distanceBetween(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val results = FloatArray(1)
        Location.distanceBetween(lat1, lng1, lat2, lng2, results)
        return results[0]
    }
}
