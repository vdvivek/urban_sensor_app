package com.example.sensorapp

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.provider.Settings
import android.util.Log
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.Firebase
import com.google.firebase.database.database
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedWriter
import java.io.File
import java.io.FileWriter
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.random.Random

data class PressureData(
    val timestamp: String,
    val pressure: Float,
    val temperature: Double,
    val latitude: Double?,
    val longitude: Double?
)

data class SensorDataFB(
    val pressure: Double,
    val temperature: Double,
    val latitude: Double?,
    val longitude: Double?
)

class MainActivity : AppCompatActivity() {
    var sensorScroll: LinearLayout? = null

    var dbHelper: DataBaseHelper? = null
    val db = Firebase.database("https://sensor-data-b0967-default-rtdb.europe-west1.firebasedatabase.app/")
    val dbRef = db.getReference("Sensors")

    lateinit var tsm: PressureSensor
    private var updateHandler: Handler? = null
    private var fetchHandler: Handler? = null
    private val updateInterval = 1000
    private val fetchInterval = 15000
    
    lateinit var lManager: LocationManager

    val dataURL = "https://waterlevel.ie/data/day/09369_0002.csv"
    var temperature = -1.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        val btn: Button = findViewById(R.id.button)
        val clr: Button = findViewById(R.id.button2)
        sensorScroll = findViewById(R.id.scrollLinear)

        dbHelper = DataBaseHelper(this)

//        ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 123)
        requestLocationPermission()

        tsm = PressureSensor(this)
        tsm.startListening()

        lManager = LocationManager(this)
        lManager.startLocationUpdates()

        updateHandler = Handler()
        fetchHandler = Handler()

        startRepeatingTask()

        btn.setOnClickListener{
//            btn.text = String.format("%f %f", latitude, longitude)
            writeToCsv(File("sdcard/Documents/dataset.csv"))
        }

        clr.setOnClickListener{
            dbHelper!!.clearData();
        }
    }

    private fun requestLocationPermission() {
        val permissionGranted = ContextCompat.checkSelfPermission(this, ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!permissionGranted) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(ACCESS_FINE_LOCATION),
                123
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 123) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permissions granted
            } else {
                // Permissions denied
            }
        }
    }

    private var updateData: Runnable = object : Runnable {
        override fun run() {
            val latitude = lManager.location?.latitude
            val longitude = lManager.location?.longitude

            if ((latitude == null) && (longitude == null)) {
                updateHandler!!.postDelayed(this, updateInterval.toLong())
                return
            }

            try {
//                val t = tsm.value.toString() + " hPa"
                val longDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
                val simpleDateFormat = SimpleDateFormat("HH:mm:ss")

                val longFormat: String = longDateFormat.format(Date())
                val simpleFormat: String = simpleDateFormat.format(Date())

                val tv: TextView = TextView(applicationContext).apply {
                    text = String.format("%s\t%10.2fhPa\t%10.2f°C\t%.4f\t%.4f", simpleFormat, tsm.value, temperature, latitude, longitude)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    )
                    textAlignment = LinearLayout.TEXT_ALIGNMENT_CENTER
                }
                sensorScroll?.addView(tv)
                Log.d("Handler", String.format("Saved (%s, %s, %s, %s)", longFormat, tsm.value, latitude, longitude))

                val newData = PressureData(longFormat, tsm.value, temperature , latitude, longitude)
                dbHelper?.insertData(newData)
//                data.add(newData)

                val fbData = SensorDataFB(newData.pressure.toDouble(), newData.temperature, newData.latitude, newData.longitude)
                val uuid = (Settings.Secure.getString(applicationContext.getContentResolver(), Settings.Secure.ANDROID_ID))
                dbRef.child(uuid).child(newData.timestamp).setValue(fbData)

            } finally {
                updateHandler!!.postDelayed(this, updateInterval.toLong())
            }
        }
    }

    private var fetchData: Runnable = object : Runnable {
        override fun run() {
            try {
                CoroutineScope(Dispatchers.Main).launch {
                    val response: String = try {
                        fetchtemperature()
                    } catch (e: IOException) {
                        Log.d("fetchData", e.toString())
                    }.toString()
                    val r2 = response.split(",").last()
                    Log.d("fetchData", "Temperature: $r2")
                    temperature = r2.toDouble()
                }
            } catch (e: Exception) {
                Log.d("fetchData", e.toString())
            } finally {
                fetchHandler!!.postDelayed(this, fetchInterval.toLong())
            }
        }
    }

    suspend fun fetchtemperature(): String = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(dataURL).build()
        var response: String
        Log.d("fetchData", "Calling ${request.url}")
        val client = OkHttpClient()
        client.newCall(request).execute().use { resp ->
            response = resp.body?.string() ?: throw IOException("Empty response body")
        }
        return@withContext response
    }

    private fun startRepeatingTask() {
        updateData.run()
        fetchData.run()
    }

    private fun stopRepeatingTask() {
        updateHandler!!.removeCallbacks(updateData)
        fetchHandler!!.removeCallbacks(fetchData)
    }

    private fun writeToCsv(file: File) {
        try {
            val data = dbHelper?.fetchData()
            BufferedWriter(FileWriter(file)).use { writer ->
                if (data != null) {
                    for (row in data) {
                        Log.d("CSVHandler", String.format("Loaded (%s, %s, %s, %s, %s)", row.timestamp, row.pressure, row.temperature, row.latitude, row.longitude))
                        writer.write(String.format(" %s, %s, %s, %s, %s", row.timestamp, row.pressure, row.temperature , row.latitude, row.longitude))
                        writer.newLine()
                    }
                }
            }
        } catch (e: Exception) {
            // Handle exception
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopRepeatingTask()
        tsm.stopListening()
        lManager.stopLocationUpdates()
    }
}