package org.latinteacher.app.srs

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** How well something is remembered: [stability] is the number of days until recall drops to 90%. */
data class Memory(val stability: Double, val difficulty: Double)

/**
 * The FSRS scheduling algorithm, version 4.5, with its published default weights.
 * Formulas follow the reference implementation (open-spaced-repetition/py-fsrs 2.5);
 * the test checks this code against that implementation's expected intervals.
 *
 * Grades: 1 = forgot, 2 = hard, 3 = good, 4 = easy. The app only uses 1 and 3.
 */
class Fsrs(
    private val w: DoubleArray = DEFAULT_WEIGHTS,
    private val retention: Double = 0.9,
    private val maximumInterval: Int = 365,
) {
    /** The memory of something answered for the first time. */
    fun first(grade: Int): Memory = Memory(max(w[grade - 1], 0.1), (w[4] - w[5] * (grade - 3)).coerceIn(1.0, 10.0))

    /** The memory after another answer, [elapsedDays] after the one before. */
    fun next(m: Memory, elapsedDays: Int, grade: Int): Memory {
        val r = retrievability(elapsedDays, m.stability)
        val difficulty = (w[7] * w[4] + (1 - w[7]) * (m.difficulty - w[6] * (grade - 3))).coerceIn(1.0, 10.0)
        val stability = if (grade == AGAIN) {
            w[11] * m.difficulty.pow(-w[12]) * ((m.stability + 1).pow(w[13]) - 1) * exp((1 - r) * w[14])
        } else {
            val hardPenalty = if (grade == 2) w[15] else 1.0
            val easyBonus = if (grade == 4) w[16] else 1.0
            m.stability * (1 + exp(w[8]) * (11 - m.difficulty) * m.stability.pow(-w[9]) *
                (exp((1 - r) * w[10]) - 1) * hardPenalty * easyBonus)
        }
        return Memory(stability, difficulty)
    }

    /** The chance of recalling it [elapsedDays] after the last answer. */
    fun retrievability(elapsedDays: Int, stability: Double): Double =
        (1 + FACTOR * max(elapsedDays, 0) / stability).pow(DECAY)

    /** Days to wait until recall has dropped to the wanted level. At least one. */
    fun interval(stability: Double): Int {
        val days = stability / FACTOR * (retention.pow(1 / DECAY) - 1)
        return min(max(days.roundToInt(), 1), maximumInterval)
    }

    companion object {
        const val AGAIN = 1
        const val GOOD = 3
        private const val DECAY = -0.5
        private val FACTOR = 0.9.pow(1 / DECAY) - 1
        val DEFAULT_WEIGHTS = doubleArrayOf(
            0.4872, 1.4003, 3.7145, 13.8206, 5.1618, 1.2298, 0.8975, 0.031, 1.6474,
            0.1367, 1.0461, 2.1072, 0.0793, 0.3246, 1.587, 0.2272, 2.8755,
        )
    }
}
