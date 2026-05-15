package com.example.sensorapp

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import androidx.core.database.getDoubleOrNull


const val dbName = "sensorApp"
const val dbVersion = 1
const val tableName = "sensorData"

class DataBaseHelper(context: Context): SQLiteOpenHelper(context, dbName, null, dbVersion) {
    override fun onCreate(db: SQLiteDatabase?) {
        Log.d("DatabaseHelper","Initializing DatabaseHelper")
        if (db != null) {
            createTable(db)
        }
        Log.d("DatabaseHelper","Initialized DatabaseHelper")
    }

    private fun createTable(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS $tableName (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "timestamp TEXT," +
                "pressure REAL," +
                "temperature REAL," +
                "latitude REAL," +
                "longitude REAL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        TODO("Not yet implemented")
    }

    fun insertData(pData: PressureData) {
        Log.d("DatabaseHelper","Inserting $pData")
        val db = this.writableDatabase
        val contentValues = ContentValues().apply {
            put("timestamp", pData.timestamp)
            put("pressure", pData.pressure)
            put("temperature", pData.temperature)
            put("latitude", pData.latitude)
            put("longitude", pData.longitude)
        }
        db.insert(tableName, null, contentValues)
        Log.d("DatabaseHelper","Inserted $pData")
    }

    fun fetchData(): MutableList<PressureData> {
        val db = this.readableDatabase
        val col = arrayOf("timestamp","pressure", "temperature", "latitude","longitude")
        val cursor = db.query(tableName, col, null, null, null, null, null)
        val result: MutableList<PressureData> = mutableListOf()
        Log.d("DatabaseHelper","Reading data from database")
        with(cursor) {
            while (moveToNext()) {
                val item = PressureData(
                    timestamp = getString(getColumnIndexOrThrow("timestamp")),
                    pressure = getFloat(getColumnIndexOrThrow("pressure")),
                    temperature = getDouble(getColumnIndexOrThrow("temperature")),
                    latitude = getDoubleOrNull(getColumnIndexOrThrow("latitude")),
                    longitude = getDoubleOrNull(getColumnIndexOrThrow("longitude"))
                )
                result.add(item)
            }
        }
        cursor.close()
        Log.d("DatabaseHelper","Read from database")
        return result
    }

    fun clearData(): Int {
        Log.d("DatabaseHelper","Cleared database")
        val db = this.writableDatabase
        val rowsCleared = db.delete(tableName, null, null)
        return  0
    }
}