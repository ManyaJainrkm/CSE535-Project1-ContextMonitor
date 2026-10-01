package com.manya.contextmonitor

// respiratoryRateCalculator: course provided helper code, unchanged.
// loadAxisFromAssets: new code to read the course CSV files on the emulator.
// Generative AI Used: Claude (Anthropic, September 30, 2026)
// Purpose: Needed help reading the X, Y and Z accelerometer CSV files into lists for the helper
// Prompt: "goal is to get a 100%, give me step by step instructions to get to the end of this."
//         (sent with the CSE 535 Project 1 guideline PDF, followed by the course helper code)

import android.content.Context
import kotlin.math.abs
import kotlin.math.pow

/** Reads one accelerometer axis from app/src/main/assets. Skips blank or non numeric lines. */
fun loadAxisFromAssets(context: Context, fileName: String): MutableList<Float> =
    context.assets.open(fileName).bufferedReader().useLines { lines ->
        lines.mapNotNull { line -> line.split(",").firstOrNull()?.trim()?.toFloatOrNull() }
            .toMutableList()
    }

fun respiratoryRateCalculator(
    accelValuesX: MutableList<Float>,
    accelValuesY: MutableList<Float>,
    accelValuesZ: MutableList<Float>,
): Int {
    var previousValue: Float
    var currentValue: Float
    previousValue = 10f
    var k = 0
    for (i in 11..<accelValuesY.size) {
        currentValue = kotlin.math.sqrt(
            accelValuesZ[i].toDouble().pow(2.0) + accelValuesX[i].toDouble()
                .pow(2.0) + accelValuesY[i].toDouble().pow(2.0)
        ).toFloat()
        if (abs(x = previousValue - currentValue) > 0.15) {
            k++
        }
        previousValue = currentValue
    }
    val ret = (k.toDouble() / 45.00)
    return (ret * 30).toInt()
}
