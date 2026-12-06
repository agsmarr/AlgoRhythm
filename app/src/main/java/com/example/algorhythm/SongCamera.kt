package com.example.algorhythm

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.algorhythm.ui.theme.AlgoDarkPurple
import com.example.algorhythm.ui.theme.AlgoLightPurple
import com.example.algorhythm.ui.theme.AlgoOrange
import com.example.algorhythm.ui.theme.AlgoPurple
import com.example.algorhythm.ui.theme.JockeyOne
import com.example.algorhythm.ui.theme.lightGray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

//Live camera for playing through a song, with a guitar-neck guide on top.
//The guide shows the nut, frets 1-5 and the strings; the user lines their guitar up with it,
//then NeckGuideTracker (NeckGuide.kt / NeckFit.kt) keeps it locked onto the real neck.
//Patrick's whole-frame detector (FretboardDetector.kt + GuitarNutTracker.kt) helps find the
//guitar while searching.
@Composable
fun SongCamera(chord: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    fun hasCameraPermission() = ContextCompat.checkSelfPermission(
        context, Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    //Ask for camera access the first time the screen opens
    var permissionGranted by remember { mutableStateOf(hasCameraPermission()) }
    val requestPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { permissionGranted = it }
    LaunchedEffect(Unit) {
        if (!permissionGranted) requestPermission.launch(Manifest.permission.CAMERA)
    }

    if (permissionGranted) {
        GuidedNeckCamera(chord, modifier)
    } else {
        //No camera yet: gray background with a button to ask again
        Box(modifier = modifier.background(lightGray), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Allow camera access to see your guitar",
                    fontSize = 22.sp,
                    fontFamily = JockeyOne,
                    color = AlgoPurple,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Button(
                    onClick = { requestPermission.launch(Manifest.permission.CAMERA) },
                    colors = ButtonDefaults.buttonColors(containerColor = AlgoLightPurple)
                ) {
                    Text("Allow camera", fontSize = 20.sp, fontFamily = JockeyOne, color = AlgoPurple)
                }
            }
        }
    }
}

@Composable
private fun GuidedNeckCamera(chord: String, modifier: Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    var error by remember { mutableStateOf<String?>(null) }
    val tracker = remember { NeckGuideTracker() }
    var target by remember { mutableStateOf<NeckPose?>(null) }   //where the tracker says the neck is
    var shown by remember { mutableStateOf<NeckPose?>(null) }    //what's on screen (eases toward target)
    var locked by remember { mutableStateOf(false) }

    //Check the camera ~5 times a second (the heavy work runs off the main thread)
    LaunchedEffect(lifecycleOwner, previewView) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val nutTracker = GuitarNutTracker()
            while (true) {
                val bitmap = if (previewView.previewStreamState.value == PreviewView.StreamState.STREAMING) {
                    previewView.bitmap
                } else {
                    null
                }
                if (bitmap != null) {
                    val pose = withContext(Dispatchers.Default) {
                        val frame = lumaFrame(bitmap, 240)
                        //Patrick's detector only helps while we're still looking for the guitar
                        val region = if (tracker.locked) null else detectorRegion(bitmap, nutTracker)
                        tracker.track(frame, region)
                    }
                    target = pose
                    locked = tracker.locked
                }
                delay(120)
            }
        }
    }

    //60fps easing so the guide glides instead of jumping between camera checks
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val goal = target
                if (goal != null) {
                    val seconds = if (last == 0L) 0.016f else ((now - last) / 1_000_000_000f).coerceAtMost(0.1f)
                    val current = shown
                    shown = if (current == null) goal else lerpPose(current, goal, easeFraction(seconds))
                }
                last = now
            }
        }
    }

    //Camera hookup (same as Patrick's FrontCameraPreview)
    DisposableEffect(context, lifecycleOwner, previewView) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val preview = Preview.Builder().build()
        var cameraProvider: ProcessCameraProvider? = null
        var disposed = false

        providerFuture.addListener({
            if (!disposed) {
                try {
                    val provider = providerFuture.get()
                    val frontCamera = CameraSelector.DEFAULT_FRONT_CAMERA
                    if (provider.hasCamera(frontCamera)) {
                        preview.surfaceProvider = previewView.surfaceProvider
                        provider.bindToLifecycle(lifecycleOwner, frontCamera, preview)
                        cameraProvider = provider
                    } else {
                        error = "Front camera unavailable."
                    }
                } catch (_: Exception) {
                    error = "Could not start the front camera."
                }
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            disposed = true
            cameraProvider?.unbind(preview)
        }
    }

    //Pulsing halo on the finger dots
    val pulse by rememberInfiniteTransition(label = "dots").animateFloat(
        initialValue = 1f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Restart),
        label = "pulse"
    )
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
    }

    val message = error
    if (message != null) {
        Box(modifier = modifier.background(lightGray), contentAlignment = Alignment.Center) {
            Text(message, fontSize = 22.sp, fontFamily = JockeyOne, color = AlgoPurple)
        }
        return
    }
    Box(modifier = modifier) {
        AndroidView(factory = { previewView }, modifier = Modifier.matchParentSize())
        Canvas(modifier = Modifier.matchParentSize()) {
            shown?.let { drawNeckGuide(it, chord, locked, pulse, textPaint) }
        }
        //Status pill at the bottom
        Text(
            if (locked) "✓ Locked on! Put your fingers on the dots" else "Line up your guitar neck with the guide",
            fontSize = 18.sp,
            fontFamily = JockeyOne,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp, start = 20.dp, end = 20.dp)
                .clip(RoundedCornerShape(50))
                .background(if (locked) LockedGreen else AlgoPurple)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        )
    }
}

private val LockedGreen = Color(0xFF2E9E5B)
private val MutedRed = Color(0xFFFF6B6B)

//Draw the neck guide: shaded neck, strings, nut + frets 1-5, fret numbers,
//X/O for muted/open strings, and big numbered finger dots for the chord
private fun DrawScope.drawNeckGuide(pose: NeckPose, chord: String, locked: Boolean, pulse: Float, paint: Paint) {
    val w = size.width
    fun at(along: Float, side: Float): Offset {
        val (x, y) = pose.point(along, side)
        return Offset(x * w, y * w)
    }
    val end = pose.fretDistance(5.5f)
    val accent = if (locked) LockedGreen else Color.White

    //Neck shading
    val neck = Path().apply {
        val a = at(0f, -0.5f)
        val b = at(end, -0.5f)
        val c = at(end, 0.5f)
        val d = at(0f, 0.5f)
        moveTo(a.x, a.y)
        lineTo(b.x, b.y)
        lineTo(c.x, c.y)
        lineTo(d.x, d.y)
        close()
    }
    drawPath(neck, Color.Black.copy(alpha = if (locked) 0.12f else 0.28f))

    //Strings
    for (string in 1..6) {
        drawLine(Color.White.copy(alpha = 0.35f), at(0f, stringSide(string)), at(end, stringSide(string)), 1.dp.toPx())
    }
    //Neck edges, nut and frets
    drawLine(accent.copy(alpha = 0.7f), at(0f, -0.5f), at(end, -0.5f), 2.dp.toPx())
    drawLine(accent.copy(alpha = 0.7f), at(0f, 0.5f), at(end, 0.5f), 2.dp.toPx())
    drawLine(accent, at(0f, -0.5f), at(0f, 0.5f), 6.dp.toPx(), StrokeCap.Round)
    for (fret in 1..5) {
        val along = pose.fretDistance(fret.toFloat())
        drawLine(accent.copy(alpha = 0.85f), at(along, -0.5f), at(along, 0.5f), 2.5.dp.toPx())
    }

    //Fret numbers under the neck
    paint.textSize = 13.dp.toPx()
    paint.color = Color.White.toArgb()
    for (fret in 1..5) {
        val middle = (pose.fretDistance(fret - 1f) + pose.fretDistance(fret.toFloat())) / 2f
        val p = at(middle, 0.8f)
        drawIntoCanvas { it.nativeCanvas.drawText(fret.toString(), p.x, p.y, paint) }
    }

    val shape = chordShapes[chord] ?: return
    val stringGap = pose.width * w * 0.164f
    val radius = (stringGap * 0.8f).coerceIn(8.dp.toPx(), 15.dp.toPx())

    //X (don't play) and O (play open) just behind the nut
    val fretted = shape.fingers.map { it.string }.toSet()
    paint.textSize = radius * 1.2f
    for (string in 1..6) {
        val label = when {
            string in shape.muted -> "X"
            string !in fretted -> "O"
            else -> null
        } ?: continue
        val p = at(-pose.fret1 * 0.35f, stringSide(string))
        paint.color = (if (label == "X") MutedRed else Color.White).toArgb()
        val baseline = p.y - (paint.ascent() + paint.descent()) / 2f
        drawIntoCanvas { it.nativeCanvas.drawText(label, p.x, baseline, paint) }
    }

    //Finger dots: pulsing halo, white ring, orange dot, finger number
    paint.color = AlgoDarkPurple.toArgb()
    paint.textSize = radius * 1.25f
    for (spot in shape.fingers) {
        val center = at(pose.fingerAlong(spot.fret), stringSide(spot.string))
        drawCircle(AlgoOrange.copy(alpha = 0.55f * (1.8f - pulse) / 0.8f), radius * pulse, center)
        drawCircle(Color.White, radius + 2.5.dp.toPx(), center)
        drawCircle(AlgoOrange, radius, center)
        val baseline = center.y - (paint.ascent() + paint.descent()) / 2f
        drawIntoCanvas { it.nativeCanvas.drawText(spot.finger.toString(), center.x, baseline, paint) }
    }
}

//Shrink a camera frame to a small grayscale image for the tracker
private fun lumaFrame(bitmap: Bitmap, width: Int): LumaFrame {
    val height = (width.toLong() * bitmap.height / bitmap.width).toInt().coerceAtLeast(1)
    val scaled = Bitmap.createScaledBitmap(bitmap, width, height, true)
    val pixels = IntArray(width * height)
    scaled.getPixels(pixels, 0, width, 0, 0, width, height)
    for (index in pixels.indices) {
        val pixel = pixels[index]
        pixels[index] = (((pixel shr 16) and 255) * 77 + ((pixel shr 8) and 255) * 150 + (pixel and 255) * 29) shr 8
    }
    return LumaFrame(pixels, width, height)
}

//Patrick's whole-frame fretboard + nut detection (same steps as his detectPreviewFrame)
private fun detectorRegion(frame: Bitmap, nutTracker: GuitarNutTracker): FretboardRegion? {
    val width = 160
    val height = (width * frame.height / frame.width).coerceIn(64, 320)
    val scaled = Bitmap.createScaledBitmap(frame, width, height, true)
    val luma = IntArray(width * height)
    val palePixels = BooleanArray(luma.size)
    scaled.getPixels(luma, 0, width, 0, 0, width, height)
    for (index in luma.indices) {
        val pixel = luma[index]
        val red = (pixel shr 16) and 255
        val green = (pixel shr 8) and 255
        val blue = pixel and 255
        luma[index] = (red * 77 + green * 150 + blue * 29) shr 8
        palePixels[index] = luma[index] >= 145 && maxOf(red, green, blue) - minOf(red, green, blue) <= 45
    }
    val detection = detectFretboard(luma, width, height, palePixels)
    val nut = nutTracker.update(luma, width, height, detection)
    return detection?.copy(nut = nut)
}
