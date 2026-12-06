package com.example.algorhythm

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

//Where the guitar neck sits on screen.
//Units: x and y are both fractions of the screen WIDTH (so angles and lengths aren't squashed
//by the tall screen). Multiply by the view width in pixels to draw.
internal data class NeckPose(
    val nutX: Float,
    val nutY: Float,
    val angle: Float,   //direction from the nut toward the body, radians (0 = pointing right)
    val width: Float,   //neck width at the nut
    val scale: Float    //scale length; fret positions come from this
) {
    val fret1: Float get() = fretDistance(1f)

    //Distance from the nut to fret n (standard 12-tone fret spacing)
    fun fretDistance(n: Float): Float = scale * (1f - 2f.pow(-n / 12f))

    //Point on the neck: `along` = distance from the nut toward the body,
    //`side` = -0.5 (top edge, low E side) .. 0.5 (bottom edge, high E side), in neck widths
    fun point(along: Float, side: Float): Pair<Float, Float> {
        val dx = cos(angle)
        val dy = sin(angle)
        return (nutX + dx * along - dy * side * width) to (nutY + dy * along + dx * side * width)
    }
}

//Where string 1..6 sits across the neck (6 = low E = top edge in the camera view)
internal fun stringSide(string: Int): Float = -0.5f + 0.09f + (6 - string) * (0.82f / 5f)

//Where a finger goes for a fret: just behind the fret wire
internal fun NeckPose.fingerAlong(fret: Int): Float {
    val before = if (fret <= 1) 0f else fretDistance((fret - 1).toFloat())
    return before + (fretDistance(fret.toFloat()) - before) * 0.7f
}

internal data class FingerSpot(val string: Int, val fret: Int, val finger: Int)
internal data class ChordShape(val fingers: List<FingerSpot>, val muted: Set<Int>)

//Beginner chord shapes. Strings: 6 = low E ... 1 = high E
internal val chordShapes: Map<String, ChordShape> = mapOf(
    "G" to ChordShape(listOf(FingerSpot(6, 3, 2), FingerSpot(5, 2, 1), FingerSpot(1, 3, 3)), emptySet()),
    "D" to ChordShape(listOf(FingerSpot(3, 2, 1), FingerSpot(1, 2, 2), FingerSpot(2, 3, 3)), setOf(6, 5)),
    "C" to ChordShape(listOf(FingerSpot(5, 3, 3), FingerSpot(4, 2, 2), FingerSpot(2, 1, 1)), setOf(6)),
    "A" to ChordShape(listOf(FingerSpot(4, 2, 1), FingerSpot(3, 2, 2), FingerSpot(2, 2, 3)), setOf(6)),
    "Am" to ChordShape(listOf(FingerSpot(4, 2, 2), FingerSpot(3, 2, 3), FingerSpot(2, 1, 1)), setOf(6)),
    "Em" to ChordShape(listOf(FingerSpot(5, 2, 2), FingerSpot(4, 2, 3)), emptySet()),
    "E" to ChordShape(listOf(FingerSpot(5, 2, 2), FingerSpot(4, 2, 3), FingerSpot(3, 1, 1)), emptySet()),
    "Dm" to ChordShape(listOf(FingerSpot(3, 2, 2), FingerSpot(2, 3, 3), FingerSpot(1, 1, 1)), setOf(6, 5)),
)

//Starting guide: neck across the lower-middle of the screen, nut on the left
//(the front camera is mirrored, so the headstock shows up on the left for a right-handed player)
internal fun defaultNeckPose(aspect: Float): NeckPose {
    val scale = 0.80f / (1f - 2f.pow(-5f / 12f))   //fret 5 lands ~80% of the way across
    val fret1 = scale * (1f - 2f.pow(-1f / 12f))
    return NeckPose(nutX = 0.10f, nutY = aspect * 0.60f, angle = 0.12f, width = 1.18f * fret1, scale = scale)
}

internal fun lerpPose(a: NeckPose, b: NeckPose, t: Float): NeckPose = NeckPose(
    a.nutX + (b.nutX - a.nutX) * t,
    a.nutY + (b.nutY - a.nutY) * t,
    a.angle + wrapAngle(b.angle - a.angle) * t,
    a.width + (b.width - a.width) * t,
    a.scale + (b.scale - a.scale) * t
)

private fun wrapAngle(a: Float): Float {
    var x = a
    while (x > Math.PI) x -= (2 * Math.PI).toFloat()
    while (x < -Math.PI) x += (2 * Math.PI).toFloat()
    return x
}

//Keeps the guide on the real guitar. Each camera check nudges the guide toward what the
//detector saw, but only if it makes sense (similar angle, size and spot), so bad frames
//can't make it jump. The screen then eases toward this at 60fps (see SongCamera.kt).
internal class NeckGuideTracker {
    var aspect = 0f
        private set
    var pose: NeckPose = defaultNeckPose(16f / 9f)
        private set
    //Locked = we've found the neck and are following it
    var locked = false
        private set
    private var missedFrames = 0

    var lastEdge = 0f
        private set
    var lastFret = 0f
        private set

    private var candidate: NeckPose? = null
    private var typicalEdge = 0f
    private var typicalFret = 0f

    //Main tracking step: look for the neck near the guide in this frame
    fun track(frame: LumaFrame, detectorRegion: FretboardRegion? = null): NeckPose {
        if (abs(frame.aspect - aspect) > 0.02f) {
            aspect = frame.aspect
            pose = defaultNeckPose(frame.aspect)
            unlock()
        }
        if (locked) follow(frame) else search(frame, detectorRegion)
        return pose
    }

    //Not locked yet: look around the guide for a clear fretboard, and lock on once two
    //checks in a row agree
    private fun search(frame: LumaFrame, detectorRegion: FretboardRegion?) {
        //Try from where we last saw it, where the guide is, and the starting guide spot
        val seeds = listOfNotNull(candidate, pose, defaultNeckPose(frame.aspect))
        var fit = seeds.mapNotNull { fitNeck(frame, it, wide = true) }
            .maxByOrNull { it.fretEvidence + it.edgeScore * 0.2f }
        //Backup: Patrick's whole-frame detector can point us at the neck
        if ((fit == null || !clearFretboard(fit)) && detectorRegion != null) {
            measureNeck(detectorRegion, frame.aspect, pose)?.let { seed ->
                fitNeck(frame, seed, wide = false)?.let { if (clearFretboard(it)) fit = it }
            }
        }
        lastEdge = fit?.edgeScore ?: 0f
        lastFret = fit?.fretEvidence ?: 0f
        val found = fit?.takeIf { clearFretboard(it) }
        if (found == null) {
            candidate = null
            return
        }
        val previous = candidate
        if (previous != null && agrees(previous, found.pose)) {
            pose = found.pose
            locked = true
            missedFrames = 0
            candidate = null
        } else {
            candidate = found.pose
        }
        learn(found)
    }

    //Locked: follow the neck. The fretting hand usually covers the first frets, so the
    //neck edges keep the angle/position right, and the nut (or frets, when visible) keeps
    //the guide from sliding along the neck. If neither is clear, the guide stays put.
    private fun follow(frame: LumaFrame) {
        val fit = fitNeck(frame, pose, wide = false)
        lastEdge = fit?.edgeScore ?: 0f
        lastFret = fit?.fretEvidence ?: 0f
        if (fit == null || fit.edgeScore < maxOf(MIN_EDGE, typicalEdge * 0.55f)) {
            missedFrames++
            if (missedFrames > LOST_AFTER) unlock()
            return
        }
        missedFrames = 0
        val fretsClear = fit.fretEvidence >= maxOf(12f, typicalFret * 0.45f)
        val nutClear = fit.nutEvidence >= maxOf(15f, typicalNut * 0.6f)
        //Edges alone can be fooled by other straight lines (shelves, light on the wall).
        //If the nut and frets haven't backed it up for ~2s, start searching again.
        unconfirmed = if (fretsClear || nutClear) 0 else unconfirmed + 1
        if (unconfirmed > UNCONFIRMED_LIMIT) {
            unlock()
            return
        }
        //Only the nut is allowed to move the guide along the neck (fret spacing looks the same
        //one fret over, so frets alone would let it slowly slide)
        val target = when {
            nutClear -> fit.pose
            fretsClear -> keepAlongNeck(pose, fit.pose).copy(scale = fit.pose.scale)
            else -> keepAlongNeck(pose, fit.pose)
        }
        pose = lerpPose(pose, target, 0.45f)
        typicalEdge = typicalEdge * 0.9f + fit.edgeScore * 0.1f
        if (fretsClear) typicalFret = typicalFret * 0.9f + fit.fretEvidence * 0.1f
        if (nutClear) typicalNut = typicalNut * 0.9f + fit.nutEvidence * 0.1f
    }

    private fun unlock() {
        unconfirmed = 0
        locked = false
        missedFrames = 0
        candidate = null
    }

    private var typicalNut = 0f
    private var unconfirmed = 0

    private fun clearFretboard(fit: NeckFit) = fit.edgeScore >= MIN_EDGE && fit.fretEvidence >= MIN_FRET_EVIDENCE

    //New angle/sideways position, but keep the old spot along the neck and the old fret size
    private fun keepAlongNeck(old: NeckPose, new: NeckPose): NeckPose {
        val dx = cos(new.angle)
        val dy = sin(new.angle)
        val along = (old.nutX - new.nutX) * dx + (old.nutY - new.nutY) * dy
        return new.copy(nutX = new.nutX + dx * along, nutY = new.nutY + dy * along, scale = old.scale)
    }

    //Remember what a good match scores in this lighting
    private fun learn(fit: NeckFit) {
        typicalEdge = if (typicalEdge == 0f) fit.edgeScore else typicalEdge * 0.8f + fit.edgeScore * 0.2f
        typicalFret = if (typicalFret == 0f) fit.fretEvidence else typicalFret * 0.8f + fit.fretEvidence * 0.2f
        typicalNut = if (typicalNut == 0f) fit.nutEvidence else typicalNut * 0.8f + fit.nutEvidence * 0.2f
    }

    private fun agrees(a: NeckPose, b: NeckPose): Boolean =
        hypot(a.nutX - b.nutX, a.nutY - b.nutY) < a.fret1 * 0.5f &&
            abs(wrapAngle(a.angle - b.angle)) < 0.07f &&
            abs(a.scale / b.scale - 1f) < 0.12f

    fun reset() {
        unlock()
        typicalEdge = 0f
        typicalFret = 0f
        typicalNut = 0f
        if (aspect > 0f) pose = defaultNeckPose(aspect)
    }
}

private data class V(val x: Float, val y: Float) {
    operator fun plus(o: V) = V(x + o.x, y + o.y)
    operator fun minus(o: V) = V(x - o.x, y - o.y)
    operator fun times(s: Float) = V(x * s, y * s)
    infix fun dot(o: V) = x * o.x + y * o.y
    val length get() = hypot(x, y)
}

private fun mid(a: V, b: V) = V((a.x + b.x) / 2f, (a.y + b.y) / 2f)

//Turn one detector result into a guide pose near `prior`, or null if it doesn't fit
internal fun measureNeck(region: FretboardRegion, aspect: Float, prior: NeckPose): NeckPose? {
    fun iso(p: FretboardPoint) = V(p.x, p.y * aspect)
    if (region.corners.size != 4) return null
    val c = region.corners.map(::iso)
    val startMid = mid(c[0], c[3])
    val endMid = mid(c[1], c[2])
    val axis = endMid - startMid
    val axisLength = axis.length
    if (axisLength < 0.05f) return null

    //Neck direction, pointed the same way as the guide (nut -> body)
    var dir = axis * (1f / axisLength)
    val priorDir = V(cos(prior.angle), sin(prior.angle))
    if ((dir dot priorDir) < 0f) dir = dir * -1f
    val angle = atan2(dir.y, dir.x)
    if (abs(wrapAngle(angle - prior.angle)) > MAX_TURN) return null
    val down = V(-dir.y, dir.x)

    //Neck width, kept within a sane range for this size of guitar
    val measuredWidth = (abs((c[3] - c[0]) dot down) + abs((c[2] - c[1]) dot down)) / 2f
    if (measuredWidth < prior.width * 0.5f || measuredWidth > prior.width * 1.9f) return null

    //Slide the guide's nut sideways onto the detected center line
    val priorNut = V(prior.nutX, prior.nutY)
    val offCenter = (priorNut - startMid) dot down
    if (abs(offCenter) > prior.width * 1.6f) return null
    var nut = priorNut - down * offCenter

    //The detected neck has to overlap the guide's first frets
    val boxStart = minOf((startMid - nut) dot dir, (endMid - nut) dot dir)
    val boxEnd = maxOf((startMid - nut) dot dir, (endMid - nut) dot dir)
    val guideEnd = prior.fretDistance(5f)
    val overlap = minOf(boxEnd, guideEnd) - maxOf(boxStart, -prior.fret1)
    if (overlap < 0.3f * guideEnd) return null

    //Slide along the neck and resize using the nut and fret wires
    val wires = region.wires.map { mid(iso(it.first), iso(it.second)) }
        .filter { abs((it - nut) dot down) < measuredWidth }
        .map { (it - nut) dot dir }
    //Find the nut. Fret spacing looks the same if everything slides by one fret, so the nut is the
    //only thing that pins down WHICH fret is which. Use the detector's nut if it found one;
    //otherwise the first wire at the headstock end of the neck is the nut, as long as that end
    //isn't cut off by the edge of the screen.
    val headEnd = if (((startMid - nut) dot dir) < ((endMid - nut) dot dir)) startMid else endMid
    val headInView = headEnd.x in 0.03f..0.97f && headEnd.y in 0.03f * aspect..0.97f * aspect
    val firstWire = wires.minOrNull()
    val detectedNut = region.nut?.let { n -> (mid(iso(n.first), iso(n.second)) - nut) dot dir }
        ?: firstWire?.takeIf { headInView && abs(it - boxStart) < prior.fret1 * 0.45f }
    val fit = fitFrets(wires, detectedNut, prior)
    var scale = prior.scale
    if (fit != null) {
        nut = nut + dir * fit.first
        scale = prior.scale * fit.second
    }

    //Real necks are ~1.2x as wide as the first fret is long; don't let width drift away from that
    val expectedWidth = 1.18f * scale * (1f - 2f.pow(-1f / 12f))
    val width = measuredWidth.coerceIn(expectedWidth * 0.7f, expectedWidth * 1.5f)
    return NeckPose(nut.x, nut.y, angle, width, scale)
}

//Find the best (shift along the neck, size factor) so the fret math lines up with the
//detected wires. Prefers small changes, so one odd frame can't pull the guide far.
private fun fitFrets(wires: List<Float>, detectedNut: Float?, prior: NeckPose): Pair<Float, Float>? {
    val f1 = prior.fret1
    if (detectedNut != null && abs(detectedNut) > f1 * 2.5f) return null
    if (wires.size < 3 && detectedNut == null) return null
    val shifts = if (detectedNut != null) listOf(detectedNut)
    else (-24..24).map { it * f1 * 1.2f / 24f }
    var best: Triple<Float, Float, Float>? = null   //shift, factor, cost
    for (shift in shifts) {
        for (k in 0..18) {
            val factor = 0.80f + k * 0.025f
            val scale = prior.scale * factor
            var cost = 0f
            var inliers = 0
            for (u in wires) {
                val along = u - shift
                if (abs(along) < f1 * 0.3f) continue   //that's the nut itself
                if (along < 0f) { cost += 1f; continue }
                val ratio = 1f - along / scale
                if (ratio <= 0.05f) { cost += 1f; continue }
                val n = (-12f * ln(ratio) / ln(2f)).roundToInt().coerceIn(1, 15)
                val predicted = scale * (1f - 2f.pow(-n / 12f))
                val gap = scale * (2f.pow(-(n - 1) / 12f) - 2f.pow(-n / 12f))
                val residual = abs(along - predicted) / gap
                if (residual < 0.2f) inliers++
                cost += minOf(residual, 0.5f) * 2f
            }
            if (wires.isNotEmpty() && inliers < minOf(3, wires.size)) continue
            //Small penalty for moving away from where the guide already is
            cost += 1.5f * abs(shift) / f1 + 8f * abs(factor - 1f)
            if (best == null || cost < best.third) best = Triple(shift, factor, cost)
        }
    }
    val result = best ?: return null
    //Too many wires that don't fit any fret = probably not the neck
    if (wires.isNotEmpty() && result.third > wires.size * 0.9f + 2f) return null
    return result.first to result.second
}

//Smooth easing for the on-screen guide: move `fraction` of the way per frame,
//using the frame time so it looks the same at any frame rate
internal fun easeFraction(seconds: Float, timeConstant: Float = 0.12f): Float =
    1f - exp(-seconds / timeConstant)

private const val MAX_TURN = 0.45f   //~25 degrees
private const val MIN_EDGE = 55f
private const val MIN_FRET_EVIDENCE = 22f
private const val LOST_AFTER = 12   //checks in a row without seeing the neck (~3s)
private const val UNCONFIRMED_LIMIT = 8   //checks in a row with no nut/fret confirmation (~2s)
