package si.mentis.eprevzemmobile.tsp

import kotlin.time.Clock

/**
 * The only source of randomness. It repeats the algorithm of `java.util.Random`,
 * because Kotlin's own Random gives different numbers for the same seed.
 */
object RandomUtils {
    private const val MULTIPLIER = 0x5DEECE66DL
    private const val INCREMENT = 0xBL
    private const val STATE_MASK = (1L shl 48) - 1
    private const val DOUBLE_UNIT = 1.0 / (1L shl 53)

    private var seed = 123L
    private var state = scramble(seed)

    fun setSeed(seed: Long) {
        this.seed = seed
        state = scramble(seed)
    }

    fun setSeedFromTime() = setSeed(Clock.System.now().toEpochMilliseconds())

    fun getSeed(): Long = seed

    /** Uniform value from 0.0 (inclusive) to 1.0 (exclusive). */
    fun nextDouble(): Double = ((next(26).toLong() shl 27) + next(27)) * DOUBLE_UNIT

    /** Uniform value from 0 (inclusive) to [upperBound] (exclusive). */
    fun nextInt(upperBound: Int): Int {
        require(upperBound > 0) { "upperBound must be positive" }
        val isPowerOfTwo = upperBound and (upperBound - 1) == 0
        if (isPowerOfTwo) return ((upperBound.toLong() * next(31)) shr 31).toInt()

        // Redraw numbers from the incomplete last interval, so all values are equally likely.
        var bits: Int
        var value: Int
        do {
            bits = next(31)
            value = bits % upperBound
        } while (bits - value + (upperBound - 1) < 0)
        return value
    }

    /** Uniform value from [lowerBound] (inclusive) to [upperBound] (exclusive). */
    fun nextInt(lowerBound: Int, upperBound: Int): Int = lowerBound + nextInt(upperBound - lowerBound)

    private fun next(bits: Int): Int {
        state = (state * MULTIPLIER + INCREMENT) and STATE_MASK
        return (state ushr (48 - bits)).toInt()
    }

    private fun scramble(seed: Long): Long = (seed xor MULTIPLIER) and STATE_MASK
}
