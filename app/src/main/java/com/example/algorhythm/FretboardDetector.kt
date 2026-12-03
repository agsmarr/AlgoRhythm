package com.example.algorhythm

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal data class FretboardPoint(val x: Float, val y: Float)
internal data class GuitarNut(val first: FretboardPoint, val second: FretboardPoint, val tracked: Boolean = false)
internal data class FretWire(val first: FretboardPoint, val second: FretboardPoint)

internal data class FretboardRegion(
    val corners: List<FretboardPoint>,
    val nut: GuitarNut? = null,
    val wires: List<FretWire> = emptyList()
)

private data class FretboardCandidate(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val score: Int
)

internal fun detectFretboard(
    luma: IntArray, width: Int, height: Int, palePixels: BooleanArray? = null
): FretboardRegion? {
    var bestRegion: FretboardRegion? = null
    var bestScore = 0
    for (degrees in -90 until 90 step 5) {
        val angle = Math.toRadians(degrees.toDouble())
        val cosine = cos(angle)
        val sine = sin(angle)
        val rotatedWidth = if (abs(degrees) > 45) height else width
        val rotatedHeight = if (abs(degrees) > 45) width else height
        fun sourceX(x: Int, y: Int) =
            width / 2.0 + (x - rotatedWidth / 2.0) * cosine - (y - rotatedHeight / 2.0) * sine
        fun sourceY(x: Int, y: Int) =
            height / 2.0 + (x - rotatedWidth / 2.0) * sine + (y - rotatedHeight / 2.0) * cosine

        val rotated = if (degrees == 0) luma else IntArray(rotatedWidth * rotatedHeight) { index ->
            val x = index % rotatedWidth
            val y = index / rotatedWidth
            val sourceX = sourceX(x, y).roundToInt()
            val sourceY = sourceY(x, y).roundToInt()
            if (sourceX in 0 until width && sourceY in 0 until height) {
                luma[sourceY * width + sourceX]
            } else {
                -1
            }
        }
        val candidate = findHorizontalFretboard(rotated, rotatedWidth, rotatedHeight) ?: continue
        if (candidate.score <= bestScore) continue
        fun inFrame(x: Int): Boolean = listOf(candidate.top, candidate.bottom).all { y ->
            sourceX(x, y) in 0.0..width.toDouble() && sourceY(x, y) in 0.0..height.toDouble()
        }
        if (!inFrame(candidate.left) || !inFrame(candidate.right)) continue
        val left = extendFretboard(rotated, rotatedWidth, candidate, -1, ::inFrame)
        val right = extendFretboard(rotated, rotatedWidth, candidate, 1, ::inFrame)
        fun point(x: Int, y: Int) = FretboardPoint(
            (sourceX(x, y) / width).toFloat(),
            (sourceY(x, y) / height).toFloat()
        )
        val corners = listOf(
            point(left, candidate.top),
            point(right, candidate.top),
            point(right, candidate.bottom),
            point(left, candidate.bottom)
        )
        bestScore = candidate.score
        fun isPale(x: Int, y: Int): Boolean {
            val sourceColumn = sourceX(x, y).roundToInt()
            val sourceRow = sourceY(x, y).roundToInt()
            return palePixels != null && sourceColumn in 0 until width && sourceRow in 0 until height &&
                palePixels[sourceRow * width + sourceColumn]
        }
        val wireCenters = findFretWires(rotated, rotatedWidth, candidate, left, right, ::inFrame)
        val nut = findNut(rotated, rotatedWidth, candidate, left, right, wireCenters, ::inFrame, ::isPale)?.let { (top, bottom) ->
            GuitarNut(point(top, candidate.top), point(bottom, candidate.bottom))
        }
        bestRegion = FretboardRegion(corners, nut, wireCenters.filter { it >= left }.map { x ->
            FretWire(point(x, candidate.top), point(x, candidate.bottom))
        })
    }
    return bestRegion
}

private fun findFretWires(
    luma: IntArray,
    width: Int,
    band: FretboardCandidate,
    left: Int,
    right: Int,
    inFrame: (Int) -> Boolean
): List<Int> {
    val bandWidth = band.bottom - band.top
    val rows = band.top + 2 until band.bottom - 2
    val searchStart = maxOf(4, left - bandWidth * 3)
    val searchEnd = minOf(width - 5, right)
    val wires = IntArray(width)
    for (x in searchStart..searchEnd) {
        if (!inFrame(x)) continue
        for (y in rows) {
            val pixel = y * width + x
            val center = luma[pixel]
            val before = luma[pixel - 3]
            val after = luma[pixel + 3]
            if (before < 0 || after < 0 || center < 0) continue
            if (abs(luma[pixel - 1] - luma[pixel + 1]) >= 20) wires[x]++
        }
    }
    return fretCenters(wires, maxOf(3, rows.count() / 2))
}

private fun findNut(
    luma: IntArray,
    width: Int,
    band: FretboardCandidate,
    left: Int,
    right: Int,
    wireCenters: List<Int>,
    inFrame: (Int) -> Boolean,
    isPale: (Int, Int) -> Boolean
): Pair<Int, Int>? {
    val bandWidth = band.bottom - band.top
    val rows = band.top + 2 until band.bottom - 2
    val searchStart = maxOf(4, left - bandWidth * 3)
    val searchEnd = minOf(width - 5, right)
    val halfWidth = bandWidth / 2f
    val middle = (band.top + band.bottom) / 2f
    val margin = maxOf(1, (halfWidth * 0.25f).roundToInt())
    if (wireCenters.size < 2) return null
    var best: Pair<Int, Int>? = null
    var bestScore = 0
    val lastCandidate = minOf(searchEnd, left + bandWidth, (left + right) / 2 - 1)
    for (x in searchStart..lastCandidate) {
        if (!inFrame(x - bandWidth * 5 / 2) || x - margin < 3 || x + margin >= width - 3) continue
        val inside = wireCenters.filter { it > x + 4 }.take(4)
        if (inside.size < 2) continue
        val gaps = (listOf(x) + inside).zipWithNext { a, b -> b - a }
        val spacing = gaps.drop(1).average()
        if (gaps.first().toDouble() !in spacing * 0.75..spacing * 1.65) continue
        // Frets become closer together from the nut toward the body.
        val regularFrets = inside.size >= 3 && gaps.first() >= gaps.last() * 1.08 &&
            gaps[1] >= gaps.last() && gaps.first() >= spacing * 0.85 &&
            gaps.drop(1).all { it.toDouble() in spacing * 0.7..spacing * 1.35 }
        if (wireCenters.any { x - it in 5..(spacing * 1.45).toInt() }) continue
        for (lean in -margin..margin) {
            val top = x - lean
            val bottom = x + lean
            if (!inFrame(top) || !inFrame(bottom)) continue
            var paleEdgeSupport = 0
            val support = rows.count { y ->
                val column = x + ((y - middle) * lean / halfWidth).roundToInt()
                val pixel = y * width + column
                val before = luma[pixel - 3]
                val after = luma[pixel + 3]
                val edgePair = before >= 0 && after >= 0 && luma[pixel] >= maxOf(before, after) + 18
                if (edgePair && isPale(column, y)) paleEdgeSupport++
                edgePair
            }
            val paleStrip = paleEdgeSupport * 5 >= rows.count() * 3
            if (!paleStrip && (!regularFrets || support * 5 < rows.count() * 3)) continue
            val score = (support * 100 + paleEdgeSupport * 20) / rows.count() - abs(x - left)
            if (score > bestScore) {
                bestScore = score
                best = top to bottom
            }
        }
    }
    return best
}

// The search window seeds the outline. Continue along the neck while its edges and
// more fret wires are visible, allowing a short gap where fingers cover the wires.
private fun extendFretboard(
    luma: IntArray,
    width: Int,
    candidate: FretboardCandidate,
    direction: Int,
    inFrame: (Int) -> Boolean
): Int {
    val neckWidth = candidate.bottom - candidate.top
    val maximumGap = neckWidth * 2
    val edgeTolerance = maxOf(2, neckWidth / 6)
    val height = luma.size / width
    val inside = candidate.top + 2 until candidate.bottom - 2
    var endpoint = if (direction < 0) candidate.left else candidate.right
    var x = endpoint + direction

    fun hasNeckEdge(at: Int, edge: Int): Boolean {
        val rows = maxOf(1, edge - edgeTolerance)..minOf(height - 2, edge + edgeTolerance)
        return rows.any { y ->
            val above = luma[(y - 1) * width + at]
            val below = luma[(y + 1) * width + at]
            above >= 0 && below >= 0 && abs(above - below) >= 20
        }
    }

    while (x in 1 until width - 1 && abs(x - endpoint) <= maximumGap && inFrame(x)) {
        val wirePixels = inside.count { y ->
            val before = luma[y * width + x - 1]
            val after = luma[y * width + x + 1]
            before >= 0 && after >= 0 && abs(before - after) >= 18
        }
        if (wirePixels * 3 >= inside.count() * 2) {
            val support = (maxOf(1, x - 3)..minOf(width - 2, x + 3)).count { at ->
                hasNeckEdge(at, candidate.top) || hasNeckEdge(at, candidate.bottom)
            }
            if (support >= 4) endpoint = x
        }
        x += direction
    }
    return endpoint
}

private fun findHorizontalFretboard(luma: IntArray, width: Int, height: Int): FretboardCandidate? {
    val window = width / 2
    var best: FretboardCandidate? = null

    for (left in listOf(width / 10, width / 4, width * 4 / 10)) {
        val right = left + window
        val horizontalEdges = IntArray(height)
        for (y in 2 until height - 2) {
            for (x in left until right) {
                val above = luma[(y - 1) * width + x]
                val below = luma[(y + 1) * width + x]
                if (above >= 0 && below >= 0 && abs(above - below) >= 20) horizontalEdges[y]++
            }
        }

        val boundaries = (2 until height - 2)
            .filter { horizontalEdges[it] >= window * 2 / 5 }
            .sortedByDescending { horizontalEdges[it] }
            .take(18)

        for (top in boundaries) {
            for (bottom in boundaries) {
                val bandHeight = bottom - top
                if (bandHeight !in maxOf(7, height / 14)..height / 3) continue
                val fretEdges = IntArray(window)
                for (x in left until right) {
                    for (y in top + 2 until bottom - 2) {
                        val before = luma[y * width + x - 1]
                        val after = luma[y * width + x + 1]
                        if (before >= 0 && after >= 0 && abs(before - after) >= 18) fretEdges[x - left]++
                    }
                }

                val frets = fretCenters(fretEdges, (bandHeight - 4) * 2 / 3)
                if (frets.size < 4) continue
                val first = frets.first()
                val last = frets.last()
                val score = (last - first) + horizontalEdges[top] + horizontalEdges[bottom]
                if (score > (best?.score ?: 0)) {
                    best = FretboardCandidate(left + first, top, left + last, bottom, score)
                }
            }
        }
    }
    return best
}

private fun fretCenters(edges: IntArray, threshold: Int): List<Int> {
    val centers = mutableListOf<Int>()
    var start = -1
    for (x in 0..edges.size) {
        if (x < edges.size && edges[x] >= threshold) {
            if (start < 0) start = x
        } else if (start >= 0) {
            val center = (start + x - 1) / 2
            if (centers.isEmpty() || center - centers.last() >= 5) centers.add(center)
            start = -1
        }
    }
    return centers
}
