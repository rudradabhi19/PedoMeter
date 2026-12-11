package com.pedo.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class DayRecord(val date: String, val steps: Int, val distance: Float, val calories: Float)

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    companion object {
        private const val DB_NAME = "pedo.db"
        private const val DB_VERSION = 1
        private const val TABLE = "history"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLE (date TEXT PRIMARY KEY, steps INTEGER NOT NULL, distance REAL NOT NULL, calories REAL NOT NULL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE")
        onCreate(db)
    }

    fun upsertDay(date: String, steps: Int, distance: Float, calories: Float) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("date", date)
            put("steps", steps)
            put("distance", distance)
            put("calories", calories)
        }
        db.insertWithOnConflict(TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getDay(date: String): DayRecord? {
        val db = readableDatabase
        val cursor = db.query(TABLE, null, "date = ?", arrayOf(date), null, null, null)
        cursor.use {
            if (it.moveToFirst()) {
                return DayRecord(
                    it.getString(it.getColumnIndexOrThrow("date")),
                    it.getInt(it.getColumnIndexOrThrow("steps")),
                    it.getFloat(it.getColumnIndexOrThrow("distance")),
                    it.getFloat(it.getColumnIndexOrThrow("calories"))
                )
            }
        }
        return null
    }

    fun getAllHistory(): List<DayRecord> {
        val list = mutableListOf<DayRecord>()
        val db = readableDatabase
        val cursor = db.query(TABLE, null, null, null, null, null, "date DESC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    DayRecord(
                        it.getString(it.getColumnIndexOrThrow("date")),
                        it.getInt(it.getColumnIndexOrThrow("steps")),
                        it.getFloat(it.getColumnIndexOrThrow("distance")),
                        it.getFloat(it.getColumnIndexOrThrow("calories"))
                    )
                )
            }
        }
        return list
    }
}
