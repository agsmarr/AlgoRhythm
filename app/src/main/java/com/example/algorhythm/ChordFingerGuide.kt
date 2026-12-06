package com.example.algorhythm

internal data class FingerDot(val point: FretboardPoint, val finger: Int)

private data class FrettedString(val string: Int, val fret: Int, val finger: Int)

internal fun chordFingerDots(chord: String, region: FretboardRegion): List<FingerDot> {
    val positions = when (chord) {
        "Em" -> listOf(FrettedString(5, 2, 2), FrettedString(4, 2, 3))
        "Am" -> listOf(FrettedString(4, 2, 2), FrettedString(3, 2, 3), FrettedString(2, 1, 1))
        "D" -> listOf(FrettedString(3, 2, 1), FrettedString(2, 3, 3), FrettedString(1, 2, 2))
        "G" -> listOf(FrettedString(6, 3, 2), FrettedString(5, 2, 1), FrettedString(1, 3, 3))
        else -> return emptyList()
    }
    val ordered = region.wires
    val nut = region.nut?.let { FretWire(it.first, it.second) }
    fun isAfterNut(wire: FretWire): Boolean {
        if (nut == null) return true
        val first = ordered.first()
        val last = ordered.last()
        val directionX = last.first.x - first.first.x
        val directionY = last.first.y - first.first.y
        val dx = wire.first.x + wire.second.x - nut.first.x - nut.second.x
        val dy = wire.first.y + wire.second.y - nut.first.y - nut.second.y
        val axisLengthSquared = directionX * directionX + directionY * directionY
        return dx * directionX + dy * directionY > axisLengthSquared * 0.03f
    }
    val wires = ordered.filter(::isAfterNut)
    if (wires.size < positions.maxOf { it.fret }) return emptyList()
    val start = nut ?: FretWire(
        interpolate(wires[0].first, wires[1].first, -1f),
        interpolate(wires[0].second, wires[1].second, -1f)
    )
    return positions.mapNotNull { position ->
        val before = if (position.fret == 1) start else wires[position.fret - 2]
        val after = wires[position.fret - 1]
        // Keep dots just behind the target fret wire. String 6 is on the upper neck edge.
        val across = 0.08f + (6 - position.string) * (0.84f / 5)
        val point = interpolate(
            interpolate(before.first, before.second, across),
            interpolate(after.first, after.second, across),
            0.72f
        )
        if (point.x in 0f..1f && point.y in 0f..1f) FingerDot(point, position.finger) else null
    }
}

private fun interpolate(a: FretboardPoint, b: FretboardPoint, fraction: Float) =
    FretboardPoint(a.x + (b.x - a.x) * fraction, a.y + (b.y - a.y) * fraction)
