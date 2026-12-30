package com.wayline.arrowescape.core.generator

/**
 * Deterministic XorShift64* PRNG ensuring identical puzzle seeds across all Android versions.
 */
class SeededRng(seed: Long) {
    private var state: Long = if (seed == 0L) 0x9E3779B97F4A7C15UL.toLong() else seed

    init {
        // Warm up with SplitMix64 avalanche
        var z = state + 0x9E3779B97F4A7C15UL.toLong()
        z = (z xor (z ushr 30)) * 0xBF58476D1CE4E5B9UL.toLong()
        z = (z xor (z ushr 27)) * 0x94D049BB133111EBUL.toLong()
        state = (z xor (z ushr 31)).let { if (it == 0L) 1L else it }
    }

    fun nextLong(): Long {
        var x = state
        x = x xor (x ushr 12)
        x = x xor (x shl 25)
        x = x xor (x ushr 27)
        state = x
        return x * 0x2545F4914F6CDD1DUL.toLong()
    }

    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive" }
        val raw = nextLong() ushr 1
        return (raw % bound).toInt()
    }

    fun nextInt(minInclusive: Int, maxInclusive: Int): Int {
        if (maxInclusive <= minInclusive) return minInclusive
        return minInclusive + nextInt(maxInclusive - minInclusive + 1)
    }

    fun nextFloat(): Float {
        return ((nextLong() ushr 40).toInt()) / (1 shl 24).toFloat()
    }

    fun nextBoolean(probability: Float = 0.5f): Boolean = nextFloat() < probability

    fun <T> shuffle(list: MutableList<T>) {
        for (i in list.lastIndex downTo 1) {
            val j = nextInt(i + 1)
            val tmp = list[i]
            list[i] = list[j]
            list[j] = tmp
        }
    }
}
