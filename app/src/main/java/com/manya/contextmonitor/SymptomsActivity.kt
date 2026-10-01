package com.manya.contextmonitor

// Generative AI Used: Claude (Anthropic, September 30, 2026)
// Purpose: Needed help writing Activity 2 (symptom ratings and saving one row to the database)
// Prompt: "goal is to get a 100%, give me step by step instructions to get to the end of this."
//         (sent with the CSE 535 Project 1 guideline PDF, followed by the course helper code)

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.RatingBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Activity 2: symptom logging. Saves heart rate, respiratory rate and 10 symptom ratings as one row. */
class SymptomsActivity : AppCompatActivity() {

    private companion object {
        const val KEY_RATINGS = "key_ratings"
    }

    // One rating per symptom. Symptoms the user never rates stay at 0.
    private var ratings = IntArray(HealthDbHelper.SYMPTOMS.size)
    private var selectedIndex = 0
    private var heartRate = 0
    private var respiratoryRate = 0

    private lateinit var ratingBar: RatingBar
    private lateinit var ratingsSummaryText: TextView
    private lateinit var uploadButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_symptoms)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        heartRate = intent.getIntExtra(SignsActivity.EXTRA_HEART_RATE, 0)
        respiratoryRate = intent.getIntExtra(SignsActivity.EXTRA_RESPIRATORY_RATE, 0)
        savedInstanceState?.getIntArray(KEY_RATINGS)?.let { ratings = it }

        val spinner = findViewById<Spinner>(R.id.symptomSpinner)
        ratingBar = findViewById(R.id.ratingBar)
        ratingsSummaryText = findViewById(R.id.ratingsSummaryText)
        uploadButton = findViewById(R.id.uploadSymptomsButton)

        spinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_item, HealthDbHelper.SYMPTOMS
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

        // When a symptom is chosen, show the rating already given to it (0 if none)
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedIndex = position
                ratingBar.rating = ratings[position].toFloat()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        // Save the star rating for the selected symptom (only when the user changes it)
        ratingBar.setOnRatingBarChangeListener { _, rating, fromUser ->
            if (fromUser) {
                ratings[selectedIndex] = rating.toInt()
                showRatingsSummary()
            }
        }

        uploadButton.setOnClickListener { uploadSymptoms() }
        showRatingsSummary()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putIntArray(KEY_RATINGS, ratings)
    }

    private fun showRatingsSummary() {
        val rated = HealthDbHelper.SYMPTOMS.indices
            .filter { ratings[it] > 0 }
            .joinToString("\n") { "${HealthDbHelper.SYMPTOMS[it]}: ${ratings[it]}/5" }
        ratingsSummaryText.text =
            "Heart rate: $heartRate bpm\nRespiratory rate: $respiratoryRate breaths/min\n\n" +
                if (rated.isEmpty()) "No symptoms rated yet. Unrated symptoms are saved as 0."
                else "Rated symptoms:\n$rated"
    }

    private fun uploadSymptoms() {
        uploadButton.isEnabled = false
        lifecycleScope.launch {
            val rowId = withContext(Dispatchers.IO) {
                HealthDbHelper(this@SymptomsActivity).use {
                    it.insertRecord(heartRate, respiratoryRate, ratings)
                }
            }
            if (rowId == -1L) {
                uploadButton.isEnabled = true
                Toast.makeText(this@SymptomsActivity, "Upload failed. Try again.", Toast.LENGTH_LONG).show()
                return@launch
            }
            Toast.makeText(
                this@SymptomsActivity,
                "Uploaded record #$rowId (12 values)",
                Toast.LENGTH_LONG
            ).show()
            // Go back to the start screen, closing the measurement screens
            val home = Intent(this@SymptomsActivity, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(home)
            finish()
        }
    }
}
