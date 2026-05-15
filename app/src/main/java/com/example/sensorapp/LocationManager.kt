package com.example.sensorapp

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.google.android.gms.location.LocationRequest
import android.os.Looper
import android.util.Log
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

class LocationManager(context: Context) {
    private var fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private lateinit var lRequest: LocationRequest
    private lateinit var lCallback: LocationCallback

    var location: Location? = null

    init {
        getLocationUpdates()
    }

    @SuppressLint("NewApi")
    fun getLocationUpdates()
    {
        lRequest = LocationRequest.Builder(10000).apply {
            setMinUpdateDistanceMeters(170f)
            setPriority(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
        }.build()

        lCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                if (result.locations.isNotEmpty()) {
                    location = result.lastLocation
                }
            }
        }
    }

    fun startLocationUpdates() {
        Log.d("LocationManager","GPS started")
        fusedLocationClient.requestLocationUpdates(lRequest, lCallback, Looper.getMainLooper())
    }

    fun stopLocationUpdates() {
        Log.d("LocationManager","GPS stopped")
        fusedLocationClient.removeLocationUpdates(lCallback)
    }
}