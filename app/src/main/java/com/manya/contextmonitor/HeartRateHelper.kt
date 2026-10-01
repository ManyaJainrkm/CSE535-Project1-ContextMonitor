package com.manya.contextmonitor

// Course provided helper code for heart rate, with four changes marked CHANGE 1 to 4.
// Generative AI Used: Claude (Anthropic, September 30, 2026)
// Purpose: The original helper read the video path through MediaStore.Images.Media.DATA
//          (deprecated since API 29, returns nothing for picked files), could crash or run
//          out of memory, and getFrameAtIndex returned no frames on the emulator.
//          Needed help adapting it for the emulator video.
// Prompt: "goal is to get a 100%, give me step by step instructions to get to the end of this."
//         (sent with the CSE 535 Project 1 guideline PDF, followed by the course helper code)

import android.content.ContentResolver
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min

suspend fun heartRateCalculator(uri: Uri, contentResolver: ContentResolver): Int {
    return withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val a = mutableListOf<Long>() // brightness sum of the sampled region, one value per frame

        try {
            // CHANGE 1: open the video directly from its URI instead of looking up a file path
            contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                retriever.setDataSource(pfd.fileDescriptor)
            } ?: throw IllegalStateException("Could not open the selected video")

            val frameCount = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT)
                ?.toIntOrNull()
                ?: throw IllegalStateException("Could not read the video's frame count")
            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?: throw IllegalStateException("Could not read the video's duration")

            val frameDuration = min(frameCount, 425)
            var i = 10
            while (i < frameDuration) {
                // CHANGE 4: emulators often cannot decode frames by index, so if that fails,
                // read the frame at the matching timestamp instead
                val bitmap = try {
                    retriever.getFrameAtIndex(i)
                } catch (e: Exception) {
                    val timeUs = i.toLong() * durationMs * 1000L / frameCount
                    retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
                }
                if (bitmap != null) {
                    // CHANGE 2: process each frame right away and free it, instead of keeping
                    // every full size frame in memory (which can crash the app)
                    require(bitmap.width >= 450 && bitmap.height >= 450) {
                        "Video frames are too small (need at least 450 x 450 pixels)"
                    }
                    var redBucket = 0L
                    for (y in 350 until 450) {
                        for (x in 350 until 450) {
                            val c: Int = bitmap.getPixel(x, y)
                            redBucket += Color.red(c) + Color.blue(c) + Color.green(c)
                        }
                    }
                    a.add(redBucket)
                    bitmap.recycle()
                }
                i += 15
            }
        } finally {
            retriever.release()
        }

        // Original helper math below, unchanged: 5 frame smoothing, then count rises above 3500
        val b = mutableListOf<Long>()
        for (i in 0 until a.lastIndex - 5) {
            val temp = (a[i] + a[i + 1] + a[i + 2] + a[i + 3] + a[i + 4]) / 4
            b.add(temp)
        }

        // CHANGE 3: fail with a clear message instead of crashing when too few frames were read
        if (b.size < 2) throw IllegalStateException("Not enough video frames to calculate heart rate")

        var x = b[0]
        var count = 0
        for (i in 1 until b.lastIndex) {
            val p = b[i]
            if ((p - x) > 3500) {
                count += 1
            }
            x = b[i]
        }
        val rate = ((count.toFloat()) * 60).toInt()
        rate / 4
    }
}