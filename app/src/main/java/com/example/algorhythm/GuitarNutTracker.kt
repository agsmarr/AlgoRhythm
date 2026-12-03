package com.example.algorhythm

import kotlin.math.abs
import kotlin.math.roundToInt

internal class GuitarNutTracker {
    private var previous: IntArray? = null
    private var previousRegion: FretboardRegion? = null
    private var previousNut: GuitarNut? = null
    private var previousWidth = 0
    private var previousHeight = 0
    private var missed = 0
    private var referenceAge = 0

    fun update(luma: IntArray, width: Int, height: Int, region: FretboardRegion?): GuitarNut? {
        if (width != previousWidth || height != previousHeight) reset()
        val old = previous
        val oldRegion = previousRegion
        val oldNut = previousNut
        val motion = if (old != null && oldRegion != null && oldNut != null && missed < 12 && referenceAge < 5) {
            trackMotion(old, luma, width, height, oldRegion)
        } else null
        fun shift(point: FretboardPoint, displacement: Pair<Int, Int>) = FretboardPoint(
            point.x + displacement.first.toFloat() / width,
            point.y + displacement.second.toFloat() / height
        )
        val tracked = if (oldNut != null) {
            motion?.let {
                GuitarNut(shift(oldNut.first, it), shift(oldNut.second, it), tracked = true)
                    .takeIf { nut -> listOf(nut.first, nut.second).all { it.x in 0f..1f && it.y in 0f..1f } }
            }
        } else null
        val detected = region?.nut?.takeIf {
            tracked == null || (
                abs(it.first.x + it.second.x - tracked.first.x - tracked.second.x) * width < 16 &&
                    abs(it.first.y + it.second.y - tracked.first.y - tracked.second.y) * height < 16
                )
        }
        val nut = (detected ?: tracked)?.takeIf {
            val reference = region ?: oldRegion ?: return@takeIf false
            val (a, b, c, d) = reference.corners
            val axisX = b.x + c.x - a.x - d.x
            val axisY = b.y + c.y - a.y - d.y
            val offsetX = it.first.x + it.second.x - (a.x + b.x + c.x + d.x) / 2
            val offsetY = it.first.y + it.second.y - (a.y + b.y + c.y + d.y) / 2
            offsetX * axisX * width * width + offsetY * axisY * height * height < 0
        }
        missed = if (nut?.tracked == false) 0 else missed + 1
        val reference = if (nut?.tracked == false) region else {
            if (oldRegion != null && motion != null) {
                oldRegion.copy(corners = oldRegion.corners.map { shift(it, motion) })
            } else null
        }
        if (nut != null && reference != null) {
            previous = luma
            previousWidth = width
            previousHeight = height
            previousRegion = reference
            previousNut = nut
            referenceAge = 0
        } else {
            // An occluded or ambiguous frame should not overwrite the last usable reference.
            referenceAge++
        }
        return nut
    }

    fun reset() {
        previous = null
        previousRegion = null
        previousNut = null
        missed = 0
        referenceAge = 0
    }

    private fun trackMotion(
        old: IntArray, current: IntArray, width: Int, height: Int, region: FretboardRegion
    ): Pair<Int, Int>? {
        val (a, b, c, d) = region.corners
        val matches = mutableListOf<Pair<Int, Int>>()
        for (step in 3..11) {
            val t = step / 12f
            for (row in 1..3) {
                val across = row / 4f
                val x = ((a.x + (b.x - a.x) * t) * (1 - across) + (d.x + (c.x - d.x) * t) * across) * width
                val y = ((a.y + (b.y - a.y) * t) * (1 - across) + (d.y + (c.y - d.y) * t) * across) * height
                matchPatch(old, current, width, height, x.roundToInt(), y.roundToInt())?.let(matches::add)
            }
        }
        val best = matches.maxByOrNull { (dx, dy) ->
            matches.count { (x, y) -> abs(x - dx) <= 1 && abs(y - dy) <= 1 }
        } ?: return null
        val agreement = matches.filter { (x, y) -> abs(x - best.first) <= 1 && abs(y - best.second) <= 1 }
        if (agreement.size < 4 || agreement.size * 2 < matches.size) return null
        return agreement.map { it.first }.sorted()[agreement.size / 2] to
            agreement.map { it.second }.sorted()[agreement.size / 2]
    }

    private fun matchPatch(
        old: IntArray, current: IntArray, width: Int, height: Int, x: Int, y: Int
    ): Pair<Int, Int>? {
        if (x !in 10 until width - 10 || y !in 10 until height - 10) return null
        val center = old[y * width + x]
        var texture = 0
        for (row in -3..3) for (col in -3..3) {
            texture += abs(old[(y + row) * width + x + col] - center)
        }
        if (texture < 350) return null
        var bestScore = Int.MAX_VALUE
        var secondScore = Int.MAX_VALUE
        var best = 0 to 0
        for (dy in -7..7) for (dx in -7..7) {
            var score = 0
            for (row in -3..3) for (col in -3..3) {
                score += abs(old[(y + row) * width + x + col] - current[(y + dy + row) * width + x + dx + col])
            }
            if (score < bestScore) {
                secondScore = bestScore
                bestScore = score
                best = dx to dy
            } else if (score < secondScore) {
                secondScore = score
            }
        }
        return best.takeIf { bestScore < 637 && bestScore * 10 < secondScore * 9 }
    }
}
