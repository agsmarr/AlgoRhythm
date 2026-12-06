package com.example.algorhythm

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

//A small grayscale camera frame. Pose units (fractions of the width) times `w` = pixels.
internal class LumaFrame(val luma: IntArray, val w: Int, val h: Int) {
    val aspect: Float get() = h.toFloat() / w

    //Brightness at a pose point (bilinear), or -1 if off screen
    fun at(p: Pair<Float, Float>): Float {
        val x = p.first * w
        val y = p.second * w
        if (x < 0f || y < 0f || x > w - 1.001f || y > h - 1.001f) return -1f
        val x0 = x.toInt()
        val y0 = y.toInt()
        val fx = x - x0
        val fy = y - y0
        val i = y0 * w + x0
        val top = luma[i] * (1 - fx) + luma[i + 1] * fx
        val bottom = luma[i + w] * (1 - fx) + luma[i + w + 1] * fx
        return top * (1 - fy) + bottom * fy
    }
}

internal data class NeckFit(
    val pose: NeckPose,
    val edgeScore: Float,
    val fretScore: Float,
    val fretEvidence: Float = 0f,   //frets brighter than the spaces between them
    val nutEvidence: Float = 0f     //bright nut + brightness change between headstock and fretboard
)

//Find the neck near `prior` by checking it against the picture:
// 1) the neck's two long edges (light/dark contrast along both sides)
// 2) the fret wires (bright lines across the neck, spaced like real frets) and the nut
//`wide` = searching for the guitar (bigger search area) instead of following it
internal fun fitNeck(frame: LumaFrame, prior: NeckPose, wide: Boolean): NeckFit? {
    val edges = fitEdges(frame, prior, wide) ?: return null
    val (pose, fretScore, nutScore) = fitFretsAlong(frame, edges.first, wide)
    val final = keepRealistic(pose)
    return NeckFit(final, edges.second, fretScore, fretEvidence(frame, final), nutScore)
}

//Are there bright fret wires exactly where the fret math says, compared with the spaces in between?
//Random texture scores ~0; a real fretboard scores clearly positive.
internal fun fretEvidence(frame: LumaFrame, pose: NeckPose): Float {
    fun crossMedian(along: Float): Float {
        val v = FloatArray(7)
        var c = 0
        for (k in 0 until 7) {
            val x = frame.at(pose.point(along, -0.33f + k * 0.11f))
            if (x >= 0f) v[c++] = x
        }
        return if (c < 4) Float.NaN else v.copyOf(c).sorted()[c / 2]
    }
    val half = 1.25f / frame.w
    fun peak(along: Float): Float {
        //Best brightness within ±1 pixel (fret wires are thin)
        var best = Float.NaN
        for (d in -2..2) {
            val v = crossMedian(along + d * half * 0.8f)
            if (!v.isNaN() && (best.isNaN() || v > best)) best = v
        }
        return best
    }
    val onFret = mutableListOf<Float>()
    val between = mutableListOf<Float>()
    for (m in 0..6) {
        val at = pose.fretDistance(m.toFloat())
        val next = pose.fretDistance((m + 1).toFloat())
        val p = peak(at)
        val q1 = crossMedian(at + (next - at) * 0.3f)
        val q2 = crossMedian(at + (next - at) * 0.7f)
        if (!p.isNaN() && !q1.isNaN() && !q2.isNaN()) {
            onFret.add(p)
            between.add((q1 + q2) / 2f)
        }
    }
    if (onFret.size < 3) return 0f
    val diffs = onFret.zip(between) { a, b -> a - b }.sorted()
    return diffs[diffs.size / 2]
}

//Real guitars: the neck is roughly as wide as the first fret is long (0.7x-1.4x once the camera
//angle squashes it), and in this view the neck spans a good part of the screen
internal fun keepRealistic(pose: NeckPose): NeckPose {
    val width = pose.width.coerceIn(0.06f, 0.4f)
    val fret1 = pose.fretDistance(1f).coerceIn(width / 1.4f, width / 0.7f)
    val scale = (fret1 / (1f - 2f.pow(-1f / 12f))).coerceIn(1.5f, 6f)
    return pose.copy(width = width, scale = scale)
}

//Step 1: angle, sideways position and width from the neck edges
private fun fitEdges(frame: LumaFrame, prior: NeckPose, wide: Boolean): Pair<NeckPose, Float>? {
    val pivot = prior.fretDistance(3f)
    fun candidate(base: NeckPose, turn: Float, slide: Float, grow: Float): NeckPose {
        val angle = base.angle + turn
        val (cx, cy) = base.point(pivot, slide)
        val width = base.width * grow
        return base.copy(
            nutX = cx - cos(angle) * pivot,
            nutY = cy - sin(angle) * pivot,
            angle = angle,
            width = width
        )
    }
    var best: NeckPose? = null
    var bestScore = 0f
    //Coarse search
    val turns = if (wide) (-8..8).map { it * 0.044f } else (-4..4).map { it * 0.026f }      //±20° / ±6°
    val slides = if (wide) (-30..30).map { it * 0.1f } else (-6..6).map { it * 0.1f }      //in neck widths
    val grows = if (wide) listOf(0.55f, 0.65f, 0.77f, 0.9f, 1f, 1.12f, 1.3f, 1.5f) else listOf(0.85f, 0.93f, 1f, 1.08f, 1.17f)
    fun realistic(c: NeckPose) = c.width in c.fret1 * 0.7f..c.fret1 * 1.4f && c.width in 0.06f..0.4f
    for (t in turns) for (s in slides) for (g in grows) {
        val c = candidate(prior, t, s, g)
        if (!realistic(c)) continue
        val score = edgeContrast(frame, c)
        if (score > bestScore) { bestScore = score; best = c }
    }
    var coarse = best ?: return null
    //Fine search around the best
    for (t in -4..4) for (s in -4..4) for (g in -3..3) {
        val c = candidate(coarse, t * 0.0044f, s * 0.025f, 1f + g * 0.02f)
        if (!realistic(c)) continue
        val score = edgeContrast(frame, c)
        if (score > bestScore) { bestScore = score; best = c }
    }
    coarse = best!!
    return coarse to bestScore
}

//How strongly both long edges of this pose sit on light/dark edges in the picture.
//Uses the best 70% of samples on each side so a hand covering part of the neck doesn't ruin it.
internal fun edgeContrast(frame: LumaFrame, pose: NeckPose): Float {
    val length = pose.fretDistance(6f)
    val start = -pose.fret1 * 0.2f
    val top = FloatArray(32)
    val bottom = FloatArray(32)
    var topCount = 0
    var bottomCount = 0
    for (i in 0 until 32) {
        val along = start + (length - start) * i / 31f
        for (edge in 0..1) {
            val sign = if (edge == 0) -1f else 1f
            val inside = frame.at(pose.point(along, sign * 0.40f))
            val outside = frame.at(pose.point(along, sign * 0.62f))
            if (inside < 0f || outside < 0f) continue
            val diff = abs(inside - outside)
            if (edge == 0) top[topCount++] = diff else bottom[bottomCount++] = diff
        }
    }
    if (topCount < 12 || bottomCount < 12) return 0f
    fun robust(values: FloatArray, n: Int): Float {
        val sorted = values.copyOf(n).sortedDescending()
        val keep = (n * 0.7f).toInt().coerceAtLeast(1)
        return sorted.take(keep).average().toFloat()
    }
    val a = robust(top, topCount)
    val b = robust(bottom, bottomCount)
    //Both edges have to be there, not just one strong line
    return (a + b) / 2f - abs(a - b) * 0.5f
}

//Step 2: slide along the neck and resize so the fret math lines up with the bright fret wires,
//with the nut at a bright line that has NO frets before it (headstock side)
private fun fitFretsAlong(frame: LumaFrame, pose: NeckPose, wide: Boolean): Triple<NeckPose, Float, Float> {
    val f1 = pose.fret1
    val step = 0.5f / frame.w   //half a pixel
    val from = -f1 * 3.5f
    val to = pose.fretDistance(9f) * 1.3f
    val n = ((to - from) / step).toInt()
    //Brightness along the neck, using the middle of the strings and a median across the neck
    //so fingers on some strings don't hide the frets
    val profile = FloatArray(n) { i ->
        val along = from + i * step
        val samples = FloatArray(7)
        var count = 0
        for (k in 0 until 7) {
            val v = frame.at(pose.point(along, -0.33f + k * 0.11f))
            if (v >= 0f) samples[count++] = v
        }
        if (count < 4) Float.NaN else samples.copyOf(count).sorted()[count / 2]
    }
    //"Ridge" strength: brighter than both neighbors ~2.5px away
    val r = 5
    val ridge = FloatArray(n) { i ->
        if (i < r || i >= n - r) 0f else {
            val c = profile[i]
            val left = profile[i - r]
            val right = profile[i + r]
            if (c.isNaN() || left.isNaN() || right.isNaN()) 0f else max(0f, c - (left + right) / 2f)
        }
    }
    //Strongest ridge within ~3 pixels (perspective bends the fret spacing a little)
    val tolerance = 6
    fun ridgeAt(along: Float): Float {
        val i = ((along - from) / step).toInt()
        if (i < tolerance || i >= n - tolerance) return 0f
        var best = 0f
        for (j in i - tolerance..i + tolerance) if (ridge[j] > best) best = ridge[j]
        return best
    }
    //Average brightness over a stretch of the neck (skips off-screen parts)
    fun meanBetween(a: Float, b: Float): Float {
        val i0 = ((a - from) / step).toInt().coerceIn(0, n - 1)
        val i1 = ((b - from) / step).toInt().coerceIn(0, n - 1)
        var sum = 0f
        var count = 0
        for (i in i0..i1) if (!profile[i].isNaN()) { sum += profile[i]; count++ }
        return if (count < 3) Float.NaN else sum / count
    }
    //The nut: a bright bar where the brightness changes between headstock and fretboard
    fun nutScore(at: Float): Float {
        val before = meanBetween(at - f1 * 0.45f, at - f1 * 0.08f)
        val after = meanBetween(at + f1 * 0.08f, at + f1 * 0.45f)
        //Headstock side lighter than the dark fretboard. Capped, and only one direction, so a
        //bright hand sitting right after a fret wire can't look like the nut.
        val jump = if (before.isNaN() || after.isNaN()) 0f else (before - after).coerceIn(0f, 35f)
        return ridgeAt(at) + 0.7f * jump
    }
    var bestShift = 0f
    var bestFactor = 1f
    var bestScore = Float.NEGATIVE_INFINITY
    //Searching: look far. Following: the nut can only move half a fret and the size a few %
    val shiftRange = if (wide) 3.5f else 0.5f
    val shifts = (-50..50).map { it * f1 * shiftRange / 50f }
    val factors = if (wide) (0..37).map { 0.7f + it * 0.02f } else (0..12).map { 0.94f + it * 0.01f }
    for (shift in shifts) {
        val nut = 2f * nutScore(shift)
        for (factor in factors) {
            val scale = pose.scale * factor
            var score = nut
            for (m in 1..6) score += ridgeAt(shift + scale * (1f - 2f.pow(-m / 12f)))
            //Headstock side of the nut should have no fret wires
            val gapBefore = scale * (2f.pow(1f / 12f) - 1f)
            score -= 1.2f * ridgeAt(shift - gapBefore)
            score -= 0.8f * ridgeAt(shift - gapBefore * 2.06f)
            //Small preference for staying put
            //Following (not searching): moving the nut a whole fret costs a lot, so fingers
            //covering the frets can't drag the guide along the neck
            score -= if (wide) (abs(shift) / f1 * 1.2f + 6f * abs(factor - 1f))
            else (abs(shift) / f1 * 30f + 150f * abs(factor - 1f))
            if (score > bestScore) {
                bestScore = score
                bestShift = shift
                bestFactor = factor
            }
        }
    }
    val (nx, ny) = pose.point(bestShift, 0f)
    return Triple(pose.copy(nutX = nx, nutY = ny, scale = pose.scale * bestFactor), bestScore, nutScore(bestShift))
}

internal val WIDTH_PER_SCALE = 1.18f * (1f - 2f.pow(-1f / 12f))

