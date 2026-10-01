package com.manya.contextmonitor

// Generative AI Used: Claude (Anthropic, September 30, 2026)
// Purpose: Needed help writing Activity 0 (record health data, delete all recorded data)
// Prompt: "goal is to get a 100%, give me step by step instructions to get to the end of this."
//         (sent with the CSE 535 Project 1 guideline PDF, followed by the course helper code)

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Activity 0: start screen. */
class MainActivity : AppCompatActivity() {

    private lateinit var recordCountText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        recordCountText = findViewById(R.id.recordCountText)

        findViewById<Button>(R.id.recordHealthDataButton).setOnClickListener {
            startActivity(Intent(this, SignsActivity::class.java))
        }

        findViewById<Button>(R.id.deleteAllDataButton).setOnClickListener {
            confirmDeleteAll()
        }
    }

    // Refresh the count every time this screen is shown (for example after an upload).
    // Opening the database here also creates it on first launch.
    override fun onResume() {
        super.onResume()
        refreshRecordCount()
    }

    private fun refreshRecordCount() {
        lifecycleScope.launch {
            val count = withContext(Dispatchers.IO) {
                HealthDbHelper(this@MainActivity).use { it.countRecords() }
            }
            recordCountText.text = "Records stored: $count"
        }
    }

    private fun confirmDeleteAll() {
        AlertDialog.Builder(this)
            .setTitle("Delete all recorded data?")
            .setMessage("This permanently removes every saved heart rate, respiratory rate and symptom entry.")
            .setPositiveButton("Delete") { _, _ -> deleteAllData() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteAllData() {
        lifecycleScope.launch {
            val deleted = withContext(Dispatchers.IO) {
                HealthDbHelper(this@MainActivity).use { it.deleteAllRecords() }
            }
            Toast.makeText(this@MainActivity, "Deleted $deleted records", Toast.LENGTH_SHORT).show()
            refreshRecordCount()
        }
    }
}
