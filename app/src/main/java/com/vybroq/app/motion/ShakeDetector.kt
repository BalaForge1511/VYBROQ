package com.vybroq.app.motion

import kotlin.math.*

// Pure Kotlin. A shake is 3 strong pushes in alternating directions within 800 ms.
class ShakeDetector {
    private var g: FloatArray? = null
    private var last = 0L
    private var quietUntil = 0L
    private val peaks = ArrayDeque<Pair<Long, FloatArray>>()

    fun feed(x: Float, y: Float, z: Float, ms: Long, sensitivity: (String) -> Float?): String? {
        val a = floatArrayOf(x, y, z)
        val grav = g ?: a.copyOf().also { g = it; last = ms }
        val dt = (ms - last).coerceIn(0, 100) / 1000f
        last = ms
        val k = dt / (0.5f + dt)
        for (i in 0..2) grav[i] += k * (a[i] - grav[i])
        val lin = FloatArray(3) { a[it] - grav[it] }
        val len = sqrt(grav.sumOf { (it * it).toDouble() }).toFloat()
        if (len < 1f || ms < quietUntil) return null
        val vertical = (0..2).sumOf { (lin[it] * grav[it] / len).toDouble() }.toFloat()
        val total = sqrt(lin.sumOf { (it * it).toDouble() }).toFloat()
        val name = if (abs(vertical) > total * 0.7f) "Vertical shake" else "Horizontal shake"
        val level = sensitivity(name) ?: return null
        if (total < 14f - 9f * level) return null
        while (peaks.isNotEmpty() && ms - peaks.first().first > 800) peaks.removeFirst()
        val prev = peaks.lastOrNull()?.second
        if (prev != null && (0..2).sumOf { (prev[it] * lin[it]).toDouble() } >= 0) return null
        peaks.addLast(ms to lin)
        if (peaks.size < 3) return null
        peaks.clear()
        quietUntil = ms + 1200
        return name
    }
}
