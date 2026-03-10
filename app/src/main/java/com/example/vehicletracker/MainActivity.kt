package com.example.vehicletracker

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import java.text.SimpleDateFormat
import java.util.*
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.DatabaseReference

class MainActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var database: DatabaseReference
    private lateinit var mMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationRequest: LocationRequest

    private lateinit var latLngText: TextView
    private lateinit var speedText: TextView
    private lateinit var timeText: TextView

    private var vehicleMarker: Marker? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        database = FirebaseDatabase.getInstance().reference
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        latLngText = findViewById(R.id.latLngText)
        speedText = findViewById(R.id.speedText)
        timeText = findViewById(R.id.timeText)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        locationRequest = LocationRequest.create().apply {
            interval = 3000
            fastestInterval = 2000
            priority = Priority.PRIORITY_HIGH_ACCURACY
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        checkLocationPermission() // <-- permission check before starting updates
    }

    private fun checkLocationPermission() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                100
            )
        } else {
            startLocationUpdates()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startLocationUpdates()
        }
    }

    private fun startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            mainLooper
        )
    }

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            val latLng = LatLng(location.latitude, location.longitude)

            // Vehicle marker with car icon
            if (vehicleMarker == null) {
                vehicleMarker = mMap.addMarker(
                    MarkerOptions()
                        .position(latLng)
                        .title("Vehicle Location")
                        .icon(BitmapDescriptorFactory.fromResource(R.drawable.ic_car))
                )
                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 17f))
            } else {
                vehicleMarker!!.position = latLng
                val cameraPosition = CameraPosition.Builder()
                    .target(latLng)
                    .zoom(17f)
                    .build()
                mMap.animateCamera(CameraUpdateFactory.newCameraPosition(cameraPosition))
            }

            // Update UI
            latLngText.text = "Latitude: ${location.latitude}\nLongitude: ${location.longitude}"
            speedText.text = "Speed: ${"%.2f".format(location.speed * 3.6)} km/h"
            val sdf = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
            timeText.text = "Last Updated: ${sdf.format(Date())}"

            // Send to Firebase with error handling
            database.child("vehicle1").setValue(
                mapOf(
                    "latitude" to location.latitude,
                    "longitude" to location.longitude,
                    "speed" to location.speed * 3.6,
                    "timestamp" to System.currentTimeMillis()
                )
            ).addOnSuccessListener {
                // Successfully saved to Firebase
            }.addOnFailureListener {
                // Failed to save, you can log or show message
            }
        }
    }
}