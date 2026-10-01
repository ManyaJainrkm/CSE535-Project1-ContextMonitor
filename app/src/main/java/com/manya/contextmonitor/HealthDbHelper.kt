package com.manya.contextmonitor

// Generative AI Used: Claude (Anthropic, September 30, 2026)
// Purpose: Needed help designing and writing the local SQLite database (create table, insert, delete all)
// Prompt: "goal is to get a 100%, give me step by step instructions to get to the end of this."
//         (sent with the CSE 535 Project 1 guideline PDF, followed by the course helper code)

import android.content.ContentValues
import android.content.Context
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Local SQL database for the app.
 * One row = one session: heart rate + respiratory rate + 10 symptom ratings (12 values),
 * plus an auto generated id and a timestamp.
 */
class HealthDbHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "health_data.db"
        const val DATABASE_VERSION = 1
        const val TABLE_NAME = "health_records"

        const val COL_ID = "id"
        const val COL_TIMESTAMP = "timestamp"
        const val COL_HEART_RATE = "heart_rate"
        const val COL_RESPIRATORY_RATE = "respiratory_rate"

        // Display names shown in the symptom list (same order as SYMPTOM_COLUMNS)
        val SYMPTOMS = listOf(
            "Nausea", "Headache", "Diarrhea", "Sore Throat", "Fever",
            "Muscle Ache", "Loss of Smell or Taste", "Cough",
            "Shortness of Breath", "Feeling Tired"
        )

        // Database column for each symptom
        val SYMPTOM_COLUMNS = listOf(
            "nausea", "headache", "diarrhea", "sore_throat", "fever",
            "muscle_ache", "loss_of_smell_or_taste", "cough",
            "shortness_of_breath", "feeling_tired"
        )
    }

    // Called once, the first time the database is opened: creates the table
    override fun onCreate(db: SQLiteDatabase) {
        val symptomColumnsSql = SYMPTOM_COLUMNS.joinToString(", ") { "$it INTEGER NOT NULL DEFAULT 0" }
        db.execSQL(
            "CREATE TABLE $TABLE_NAME (" +
                "$COL_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "$COL_TIMESTAMP INTEGER NOT NULL, " +
                "$COL_HEART_RATE INTEGER NOT NULL, " +
                "$COL_RESPIRATORY_RATE INTEGER NOT NULL, " +
                symptomColumnsSql +
                ")"
        )
    }

    // Only runs if DATABASE_VERSION is increased later: rebuild the table
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_NAME")
        onCreate(db)
    }

    /** Inserts one session. Returns the new row id, or -1 if the insert failed. */
    fun insertRecord(heartRate: Int, respiratoryRate: Int, symptomRatings: IntArray): Long {
        require(symptomRatings.size == SYMPTOM_COLUMNS.size) {
            "Expected ${SYMPTOM_COLUMNS.size} symptom ratings, got ${symptomRatings.size}"
        }
        val values = ContentValues().apply {
            put(COL_TIMESTAMP, System.currentTimeMillis())
            put(COL_HEART_RATE, heartRate)
            put(COL_RESPIRATORY_RATE, respiratoryRate)
            SYMPTOM_COLUMNS.forEachIndexed { index, column -> put(column, symptomRatings[index]) }
        }
        return writableDatabase.insert(TABLE_NAME, null, values)
    }

    /** Deletes every stored row. Returns how many rows were deleted. */
    fun deleteAllRecords(): Int = writableDatabase.delete(TABLE_NAME, null, null)

    /** Number of rows currently stored. */
    fun countRecords(): Long = DatabaseUtils.queryNumEntries(readableDatabase, TABLE_NAME)
}
