package com.manya.contextmonitor

// Generative AI Used: Claude (Anthropic, September 30, 2026)
// Purpose: Needed help writing Activity 1 (heart rate from video, respiratory rate from CSV data)
// Prompt: "goal is to get a 100%, give me step by step instructions to get to the end of this."
//         (sent with the CSE 535 Project 1 guideline PDF, followed by the course helper code)

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Activity 1: measures heart rate and respiratory rate. */
class SignsActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_HEART_RATE = "extra_heart_rate"
        const val EXTRA_RESPIRATORY_RATE = "extra_respiratory_rate"
        private const val NOT_MEASURED = -1

        // Course provided emulator data, stored in app/src/main/assets
        private const val CSV_X = "CSVBreatheX.csv"
        private const val CSV_Y = "CSVBreatheY.csv"
        private const val CSV_Z = "CSVBreatheZ.csv"
    }

    private var heartRate = NOT_MEASURED
    private var respiratoryRate = NOT_MEASURED

    private lateinit var heartRateText: TextView
    private lateinit var respiratoryRateText: TextView
    private lateinit var statusText: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var measureHeartRateButton: Button
    private lateinit var measureRespiratoryRateButton: Button
    private lateinit var symptomsButton: Button

    // Opens the file picker so the user can choose the heart rate video; returns its URI
    private val pickVideo =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                measureHeartRate(uri)
            } else {
                statusText.text = "No video selected. Tap Measure heart rate to choose one."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_signs)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        heartRateText = findViewById(R.id.heartRateText)
        respiratoryRateText = findViewById(R.id.respiratoryRateText)
        statusText = findViewById(R.id.statusText)
        progressBar = findViewById(R.id.progressBar)
        measureHeartRateButton = findViewById(R.id.measureHeartRateButton)
        measureRespiratoryRateButton = findViewById(R.id.measureRespiratoryRateButton)
        symptomsButton = findViewById(R.id.symptomsButton)

        // Keep measured values if the screen is recreated (for example on rotation)
        heartRate = savedInstanceState?.getInt(EXTRA_HEART_RATE, NOT_MEASURED) ?: NOT_MEASURED
        respiratoryRate = savedInstanceState?.getInt(EXTRA_RESPIRATORY_RATE, NOT_MEASURED) ?: NOT_MEASURED
        showResults()

        measureHeartRateButton.setOnClickListener { pickVideo.launch(arrayOf("video/*")) }
        measureRespiratoryRateButton.setOnClickListener { measureRespiratoryRate() }
        symptomsButton.setOnClickListener { openSymptoms() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(EXTRA_HEART_RATE, heartRate)
        outState.putInt(EXTRA_RESPIRATORY_RATE, respiratoryRate)
    }

    private fun measureHeartRate(videoUri: Uri) {
        setBusy(true, "Calculating heart rate from the video. This can take 3 to 4 minutes.")
        lifecycleScope.launch {
            try {
                heartRate = heartRateCalculator(videoUri, contentResolver)
                setBusy(false, "Heart rate measured.")
            } catch (e: CancellationException) {
                throw e // screen was closed; let the coroutine stop normally
            } catch (e: Exception) {
                setBusy(false, "Heart rate failed: ${e.message}. Choose the course heart rate video and try again.")
            }
            showResults()
        }
    }

    private fun measureRespiratoryRate() {
        setBusy(true, "Calculating respiratory rate from 45 seconds of accelerometer data.")
        lifecycleScope.launch {
            try {
                respiratoryRate = withContext(Dispatchers.IO) {
                    val x = loadAxisFromAssets(this@SignsActivity, CSV_X)
                    val y = loadAxisFromAssets(this@SignsActivity, CSV_Y)
                    val z = loadAxisFromAssets(this@SignsActivity, CSV_Z)
                    // Use the same number of samples from each axis so indexes never go out of range
                    val n = minOf(x.size, y.size, z.size)
                    respiratoryRateCalculator(
                        x.subList(0, n).toMutableList(),
                        y.subList(0, n).toMutableList(),
                        z.subList(0, n).toMutableList()
                    )
                }
                setBusy(false, "Respiratory rate measured.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                setBusy(false, "Respiratory rate failed: ${e.message}. Check that the 3 CSV files are in the assets folder.")
            }
            showResults()
        }
    }

    private fun openSymptoms() {
        if (heartRate == NOT_MEASURED || respiratoryRate == NOT_MEASURED) {
            Toast.makeText(this, "Measure heart rate and respiratory rate first", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(this, SymptomsActivity::class.java)
            .putExtra(EXTRA_HEART_RATE, heartRate)
            .putExtra(EXTRA_RESPIRATORY_RATE, respiratoryRate)
        startActivity(intent)
    }

    private fun showResults() {
        heartRateText.text =
            if (heartRate == NOT_MEASURED) "Heart rate: not measured" else "Heart rate: $heartRate bpm"
        respiratoryRateText.text =
            if (respiratoryRate == NOT_MEASURED) "Respiratory rate: not measured"
            else "Respiratory rate: $respiratoryRate breaths/min"
    }

    // Disables the buttons while a measurement runs so it cannot be started twice
    private fun setBusy(busy: Boolean, message: String) {
        progressBar.visibility = if (busy) View.VISIBLE else View.GONE
        measureHeartRateButton.isEnabled = !busy
        measureRespiratoryRateButton.isEnabled = !busy
        symptomsButton.isEnabled = !busy
        statusText.text = message
    }
}
