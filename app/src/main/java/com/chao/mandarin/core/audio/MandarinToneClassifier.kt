package com.chao.mandarin.core.audio

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class ToneClassification(
    val detectedTone: Int,
    val confidence: Float,
    val toneScoreForExpected: Int,
    val contourPoints: List<Float>,
    val idealReferencePoints: List<Float>
)

/**
 * Classifies a Chao 1..5 normalized F0 pitch contour into Mandarin tones 1..5
 * and scores it against the expected spoken (sandhi-resolved) tone.
 */
object MandarinToneClassifier {

    fun idealContourFor(tone: Int, isHalfThird: Boolean = false, points: Int = 20): List<Float> {
        if (points < 2) return emptyList()
        return List(points) { i ->
            val t = i.toFloat() / (points - 1)
            when (tone) {
                1 -> 4.5f // 55 high flat
                2 -> 2.4f + 2.2f * t // 35 rising
                3 -> if (isHalfThird) {
                    2.3f - 1.0f * t // 21 half-third low falling
                } else {
                    // 214 dipping contour
                    if (t <= 0.45f) {
                        val u = t / 0.45f
                        2.4f - 1.2f * u
                    } else {
                        val u = (t - 0.45f) / 0.55f
                        1.2f + 2.2f * u
                    }
                }
                4 -> 4.8f - 3.5f * t // 51 sharp falling
                else -> 2.8f - 0.4f * t // neutral short mid-low
            }
        }
    }

    fun classify(
        contour: List<Float>,
        expectedSpokenTone: Int,
        isHalfThird: Boolean = false,
        durationMs: Long = 250L
    ): ToneClassification {
        val ideal = idealContourFor(expectedSpokenTone, isHalfThird, points = maxOf(contour.size, 20))
        if (contour.size < 3) {
            return ToneClassification(
                detectedTone = 0,
                confidence = 0f,
                toneScoreForExpected = 65,
                contourPoints = emptyList(),
                idealReferencePoints = ideal
            )
        }

        val edgeCount = maxOf(1, (contour.size * 0.2f).roundToInt())
        val start = contour.take(edgeCount).average().toFloat()
        val end = contour.takeLast(edgeCount).average().toFloat()
        val midStart = (contour.size * 0.30f).toInt().coerceIn(0, contour.lastIndex)
        val midEnd = (contour.size * 0.70f).toInt().coerceIn(midStart + 1, contour.size)
        val midSlice = contour.subList(midStart, midEnd)
        val minMid = midSlice.minOrNull() ?: start
        val mean = contour.average().toFloat()
        val maxVal = contour.maxOrNull() ?: mean
        val minVal = contour.minOrNull() ?: mean
        val range = maxVal - minVal
        val slope = end - start
        val dip = minOf(start, end) - minMid

        val (detected, confidence) = when {
            // Neutral tone check for short low-variation expected T5
            expectedSpokenTone == 5 && durationMs < 200L && range < 1.25f -> 5 to 0.78f

            // Flat high (T1) — strong rule for isolated constant-pitch syllables
            abs(slope) < 0.55f && range < 0.90f -> {
                if (mean >= 2.65f) 1 to 0.90f
                else if (expectedSpokenTone == 5) 5 to 0.72f
                else 3 to 0.65f
            }

            // Full dipping T3 (214): pronounced V-valley in middle
            dip >= 0.55f && minMid <= 2.35f -> 3 to (0.78f + (dip - 0.55f).coerceAtMost(0.2f))

            // Sharp falling T4 (51)
            (slope <= -0.95f && start >= 3.0f) || slope <= -1.25f -> {
                if (isHalfThird && expectedSpokenTone == 3 && start <= 2.95f && slope > -1.8f) {
                    3 to 0.80f
                } else {
                    4 to (0.78f + (abs(slope) - 0.95f).coerceAtMost(0.2f) * 0.5f)
                }
            }

            // Rising T2 (35)
            slope >= 0.65f && end >= 3.05f -> 2 to (0.78f + (slope - 0.65f).coerceAtMost(0.2f) * 0.5f)

            // Low falling / half-third T3 (21)
            mean <= 2.65f && end <= 2.75f -> 3 to 0.76f

            // High-ish flat T1
            abs(slope) < 0.75f && range < 1.2f && mean >= 2.85f -> 1 to 0.78f

            // Fallback based on gentle slope direction
            slope <= -0.55f -> if (expectedSpokenTone == 3 && isHalfThird) 3 to 0.65f else 4 to 0.58f
            slope >= 0.45f -> 2 to 0.58f
            else -> if (mean >= 3.0f) 1 to 0.55f else 5 to 0.52f
        }

        val score = computeScore(
            contour = contour,
            ideal = ideal,
            detectedTone = detected,
            expectedTone = expectedSpokenTone,
            isHalfThird = isHalfThird,
            slope = slope,
            range = range,
            confidence = confidence
        )

        return ToneClassification(
            detectedTone = detected,
            confidence = confidence.coerceIn(0f, 1f),
            toneScoreForExpected = score.coerceIn(0, 100),
            contourPoints = contour,
            idealReferencePoints = ideal
        )
    }

    private fun computeScore(
        contour: List<Float>,
        ideal: List<Float>,
        detectedTone: Int,
        expectedTone: Int,
        isHalfThird: Boolean,
        slope: Float,
        range: Float,
        confidence: Float
    ): Int {
        val sampleCount = minOf(contour.size, ideal.size)
        var sqErr = 0.0
        for (i in 0 until sampleCount) {
            val d = (contour[i] - ideal[i]).toDouble()
            sqErr += d * d
        }
        val rmse = sqrt(sqErr / maxOf(1, sampleCount)).toFloat()
        val shapeBonus = ((1.8f - rmse).coerceIn(0f, 1.8f) / 1.8f * 16f).roundToInt()

        // Half-third spoken gently low-falling matches expected T3
        val halfThirdAccepted = expectedTone == 3 && isHalfThird && (detectedTone == 3 || (slope <= -0.4f && contour.last() <= 2.7f))

        return when {
            detectedTone == expectedTone || halfThirdAccepted -> {
                (82 + shapeBonus).coerceIn(82, 98)
            }

            // Neutral tone is forgiving when duration/pitch stays moderate
            expectedTone == 5 && range < 1.8f -> 74

            // Confident mismatch: clearly flag tone error so learners can fix it!
            confidence >= 0.70f -> (58 - ((rmse * 10f).roundToInt().coerceIn(0, 30))).coerceIn(25, 58)

            // Moderate mismatch / ambiguous evidence
            else -> (66 - ((rmse * 6f).roundToInt().coerceIn(0, 14))).coerceIn(50, 72)
        }
    }
}
