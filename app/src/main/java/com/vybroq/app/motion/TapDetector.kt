package com.vybroq.app.motion

import kotlin.math.abs

// Two sharp front-to-back knocks, 120 to 500 ms apart.
class TapDetector {
    private var prev: FloatArray? = null
    private var prevJerk = 0f
    private var first = 0L
    private var quietUntil = 0L

    fun feed(x: Float, y: Float, z: Float, ms: Long, sensitivity: Float): Boolean {
        val p = prev
        prev = floatArrayOf(x, y, z)
        if (p == null) return false
        val jerk = abs(z - p[2])
        val side = abs(x - p[0]) + abs(y - p[1])
        val limit = 7f - 4f * sensitivity
        val spike = jerk > limit && jerk > side && prevJerk < limit * 0.4f
        prevJerk = jerk
        if (!spike || ms < quietUntil) return false
        val gap = ms - first
        if (first != 0L && gap in 120..500) {
            first = 0L
            quietUntil = ms + 1000
            return true
        }
        if (first == 0L || gap > 500) first = ms
        return false
    }
}
