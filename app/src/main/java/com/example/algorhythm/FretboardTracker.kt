package com.example.algorhythm

import kotlin.math.abs
import kotlin.math.hypot

internal class FretboardTracker {
    private val recent = ArrayDeque<FretboardRegion>()
    private var displayed: FretboardRegion? = null
    private var missedFrames = 0

    fun update(detection: FretboardRegion?): FretboardRegion? {
        val previous = recent.lastOrNull()
        if (detection == null || (previous != null &&
                (!canReuse(previous, detection) || distance(center(previous), center(detection)) > 0.10f))
        ) {
            missedFrames++
            if (missedFrames >= 3) reset()
            return displayed
        }
        missedFrames = 0
        recent.addLast(detection)
        if (recent.size > 3) recent.removeFirst()
        val target = constrainHeadstockEdge(extendUsingRecentFrames(detection), detection.nut)
        displayed = displayed?.let { smooth(it, target) } ?: target
        return displayed
    }

    private fun constrainHeadstockEdge(region: FretboardRegion, nut: GuitarNut?): FretboardRegion {
        val (headTop, bodyTop, bodyBottom, headBottom) = region.corners
        val head = midpoint(headTop, headBottom)
        val body = midpoint(bodyTop, bodyBottom)
        val axis = body - head
        val length = hypot(axis.x, axis.y)
        if (length == 0f) return region
        val direction = axis.scaled(1f / length)
        val boundary = if (nut != null) {
            midpoint(nut.first, nut.second)
        } else {
            val previous = displayed ?: return region
            val first = midpoint(previous.corners[0], previous.corners[3])
            val second = midpoint(previous.corners[1], previous.corners[2])
            if ((second - first).dot(direction) >= 0f) first else second
        }
        val trim = (boundary - head).dot(direction)
        // If the nut is outside this detected section, leave the section alone.
        if (trim <= 0f || trim >= length) return region
        val fraction = trim / length
        return region.copy(corners = listOf(
            headTop + (bodyTop - headTop).scaled(fraction),
            bodyTop,
            bodyBottom,
            headBottom + (bodyBottom - headBottom).scaled(fraction)
        ))
    }

    private fun extendUsingRecentFrames(detection: FretboardRegion): FretboardRegion {
        val (start, end, oppositeEnd, oppositeStart) = detection.corners
        val axis = end - start
        val length = hypot(axis.x, axis.y)
        if (length == 0f) return detection
        val direction = axis.scaled(1f / length)
        val neckWidth = hypot(oppositeStart.x - start.x, oppositeStart.y - start.y)
        val matching = recent.filter { canReuse(it, detection) }
        val endpoints = matching.flatMap { region ->
            val corners = region.corners
            listOf(
                midpoint(corners[0], corners[3]),
                midpoint(corners[1], corners[2])
            )
        }.map { (it - midpoint(start, oppositeStart)).dot(direction) }
        val left = (endpoints.minOrNull() ?: 0f).coerceIn(-2 * neckWidth, 0f)
        val right = ((endpoints.maxOrNull() ?: length) - length).coerceIn(0f, 2 * neckWidth)
        fun extend(a: FretboardPoint, b: FretboardPoint, amount: Float): Pair<FretboardPoint, FretboardPoint> {
            val offset = direction.scaled(amount)
            val extendedA = a + offset
            val extendedB = b + offset
            return if (extendedA.inFrame() && extendedB.inFrame()) extendedA to extendedB else a to b
        }
        val (trackedStart, trackedOppositeStart) = extend(start, oppositeStart, left)
        val (trackedEnd, trackedOppositeEnd) = extend(end, oppositeEnd, right)
        return detection.copy(corners = listOf(trackedStart, trackedEnd, trackedOppositeEnd, trackedOppositeStart))
    }

    fun reset() {
        recent.clear()
        displayed = null
        missedFrames = 0
    }

    private fun smooth(previous: FretboardRegion, target: FretboardRegion): FretboardRegion {
        val old = previous.corners
        val next = target.corners
        // The detector can reverse corner order as the neck passes through vertical.
        val shift = if ((old[1] - old[0]).dot(next[1] - next[0]) < 0f) 2 else 0
        val deltas = old.indices.map { next[(it + shift) % next.size] - old[it] }
        val largestMove = deltas.maxOf { hypot(it.x, it.y) }
        // Apply the same blend to every corner so the box moves as a whole.
        val blend = if (largestMove > 0f) minOf(0.45f, 0.04f / largestMove) else 0.45f
        return target.copy(corners = old.zip(deltas) { point, delta -> point + delta.scaled(blend) })
    }

    private fun canReuse(previous: FretboardRegion, current: FretboardRegion): Boolean {
        val (start, end, oppositeEnd, oppositeStart) = current.corners
        val currentStart = midpoint(start, oppositeStart)
        val currentEnd = midpoint(end, oppositeEnd)
        val axis = currentEnd - currentStart
        val length = hypot(axis.x, axis.y)
        if (length == 0f) return false
        val direction = axis.scaled(1f / length)
        val (oldStart, oldEnd, oldOppositeEnd, oldOppositeStart) = previous.corners
        val first = midpoint(oldStart, oldOppositeStart) - currentStart
        val last = midpoint(oldEnd, oldOppositeEnd) - currentStart
        val oldAxis = last - first
        val oldLength = hypot(oldAxis.x, oldAxis.y)
        if (abs(oldAxis.dot(direction)) < oldLength * 0.97f) return false
        val crossTrack = FretboardPoint(-direction.y, direction.x)
        val neckWidth = hypot(oppositeStart.x - start.x, oppositeStart.y - start.y)
        if (abs(midpoint(first, last).dot(crossTrack)) > neckWidth * 0.6f) return false
        val low = minOf(first.dot(direction), last.dot(direction))
        val high = maxOf(first.dot(direction), last.dot(direction))
        val overlap = minOf(length, high) - maxOf(0f, low)
        return overlap >= 0.65f * minOf(length, oldLength)
    }
}

private fun center(region: FretboardRegion) = midpoint(region.corners[0], region.corners[2])
private fun distance(a: FretboardPoint, b: FretboardPoint) = hypot(a.x - b.x, a.y - b.y)
private fun midpoint(a: FretboardPoint, b: FretboardPoint) = (a + b).scaled(0.5f)
private operator fun FretboardPoint.plus(other: FretboardPoint) = FretboardPoint(x + other.x, y + other.y)
private operator fun FretboardPoint.minus(other: FretboardPoint) = FretboardPoint(x - other.x, y - other.y)
private fun FretboardPoint.scaled(factor: Float) = FretboardPoint(x * factor, y * factor)
private fun FretboardPoint.dot(other: FretboardPoint) = x * other.x + y * other.y
private fun FretboardPoint.inFrame() = x in 0f..1f && y in 0f..1f
