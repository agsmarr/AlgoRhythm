package com.example.algorhythm

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Paint
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext

private val testChords = listOf("Em", "Am", "D")

@Composable
fun CameraTestScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    fun hasCameraPermission() = ContextCompat.checkSelfPermission(
        context, Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    var permissionGranted by remember { mutableStateOf(hasCameraPermission()) }
    val requestPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { permissionGranted = it }
    var testVideo by remember { mutableStateOf<Uri?>(null) }
    val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) {
        if (it != null) testVideo = it
    }

    var chordIndex by rememberSaveable { mutableIntStateOf(0) }
    var simulatedMatch by remember { mutableStateOf(false) }
    val chord = testChords.getOrNull(chordIndex)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> permissionGranted = hasCameraPermission()
                Lifecycle.Event.ON_PAUSE -> simulatedMatch = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(chordIndex, simulatedMatch) {
        if (chord != null && simulatedMatch) {
            delay(1_000)
            if (simulatedMatch && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                simulatedMatch = false
                chordIndex++
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text("Back") }
        Text("Camera Test", style = MaterialTheme.typography.headlineMedium)
        val video = testVideo
        if (video != null) {
            TextButton(onClick = { testVideo = null }) { Text("Back to live camera") }
            RecordedFretboardPreview(video, Modifier.weight(1f).fillMaxWidth())
        } else if (chord == null) {
            Text("Test complete")
            Button(onClick = { chordIndex = 0 }) { Text("Restart") }
        } else {
            Text("Target chord: $chord", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { pickVideo.launch("video/*") }) { Text("Test a recording") }
            if (permissionGranted) {
                FrontCameraPreview(chord, Modifier.weight(1f).fillMaxWidth())
            } else {
                Text("Allow camera access to see the front-camera preview.")
                Button(onClick = { requestPermission.launch(Manifest.permission.CAMERA) }) {
                    Text("Allow camera")
                }
            }
            Text(if (simulatedMatch) "Holding for one second…" else "Automatic fingering checks are pending.")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Simulate correct fingering")
                Switch(checked = simulatedMatch, onCheckedChange = { simulatedMatch = it })
            }
        }
    }
}

private data class RecordedFrame(
    val bitmap: Bitmap,
    val region: FretboardRegion?,
    val positionMillis: Long,
    val presentationTimeUs: Long?
)

private const val recordingSampleMillis = 200L

@Composable
private fun RecordedFretboardPreview(video: Uri, modifier: Modifier) {
    val context = LocalContext.current
    var guideChord by remember(video) { mutableIntStateOf(0) }
    val chord = testChords[guideChord]
    TextButton(onClick = { guideChord = (guideChord + 1) % testChords.size }) {
        Text("Target: $chord · Change chord")
    }
    val tracker = remember(video) { FretboardTracker() }
    val nutTracker = remember(video) { GuitarNutTracker() }
    var requestedPosition by remember(video) { mutableStateOf(0L) }
    var durationMillis by remember(video) { mutableStateOf<Long?>(null) }
    var frame by remember(video) { mutableStateOf<RecordedFrame?>(null) }
    var failed by remember(video) { mutableStateOf(false) }
    var analyzing by remember(video) { mutableStateOf(false) }
    var attemptedPosition by remember(video) { mutableStateOf<Long?>(null) }
    val loading = attemptedPosition != requestedPosition
    var playing by remember(video) { mutableStateOf(false) }
    val nextPosition = (requestedPosition + recordingSampleMillis).takeIf {
        val duration = durationMillis
        duration == null || it < duration
    }

    LaunchedEffect(playing, loading, failed, nextPosition) {
        if (playing && !loading) {
            if (failed || nextPosition == null) {
                playing = false
            } else {
                delay(recordingSampleMillis)
                requestedPosition = nextPosition
            }
        }
    }

    LaunchedEffect(video) {
        var decoder: RecordingFrameDecoder? = null
        var fallback: MediaMetadataRetriever? = null
        try {
            withContext(Dispatchers.IO) {
                try {
                    decoder = RecordingFrameDecoder(context, video)
                } catch (exception: Exception) {
                    Log.w("RecordingPreview", "Could not start sequential decoder", exception)
                }
            }
            durationMillis = decoder?.durationMillis
            snapshotFlow { requestedPosition }.collect { position ->
                failed = false
                val decoded = withContext(Dispatchers.IO) {
                    val output = try {
                        decoder?.frameAt(position)
                    } catch (exception: Exception) {
                        Log.w("RecordingPreview", "Sequential decoder failed at $position ms", exception)
                        null
                    }
                    if (output != null) {
                        RecordedFrame(output.bitmap, null, position, output.presentationTimeUs)
                    } else {
                        try {
                            val reader = fallback ?: MediaMetadataRetriever().also {
                                try {
                                    it.setDataSource(context, video)
                                    fallback = it
                                } catch (exception: Exception) {
                                    it.release()
                                    throw exception
                                }
                            }
                            val duration = reader.extractMetadata(
                                MediaMetadataRetriever.METADATA_KEY_DURATION
                            )?.toLongOrNull()?.takeIf { it > 0 }
                            if (duration != null) durationMillis = duration
                            reader.getFrameAtTime(position * 1_000, MediaMetadataRetriever.OPTION_CLOSEST)
                                ?.let { RecordedFrame(it, null, position, null) }
                        } catch (exception: Exception) {
                            Log.w("RecordingPreview", "Fallback decoder failed at $position ms", exception)
                            null
                        }
                    }
                }
                if (decoded != null) {
                    val previous = frame?.positionMillis
                    if (previous != null && position != previous + recordingSampleMillis) {
                        tracker.reset()
                        nutTracker.reset()
                    }
                    frame = decoded
                    analyzing = true
                    val region = withContext(Dispatchers.Default) { detectPreviewFrame(decoded.bitmap, tracker, nutTracker) }
                    frame = decoded.copy(region = region)
                    analyzing = false
                } else {
                    tracker.reset()
                    nutTracker.reset()
                }
                failed = decoded == null
                attemptedPosition = position
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            tracker.reset()
            nutTracker.reset()
            analyzing = false
            failed = true
            attemptedPosition = requestedPosition
        } finally {
            withContext(NonCancellable + Dispatchers.IO) {
                try {
                    decoder?.close()
                } finally {
                    fallback?.release()
                }
            }
        }
    }

    val currentFrame = frame
    Box(modifier, contentAlignment = Alignment.Center) {
        if (currentFrame != null && !failed) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val bitmap = currentFrame.bitmap
                val aspectRatio = bitmap.width.toFloat() / bitmap.height
                val imageWidth = minOf(maxWidth, maxHeight * aspectRatio)
                val imageHeight = imageWidth / aspectRatio
                Box(Modifier.align(Alignment.Center).size(imageWidth, imageHeight)) {
                    key(currentFrame.positionMillis) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Recording frame",
                            modifier = Modifier.matchParentSize(),
                            contentScale = ContentScale.FillBounds
                        )
                    }
                    FretboardOverlay(currentFrame.region, chord, Modifier.matchParentSize())
                }
            }
        }
        if (failed) Text(
            if (currentFrame == null) "Could not decode a video frame on this device."
            else "Could not read this frame. Try stepping forward or back."
        )
        else if (loading) Text("Reading frame…")
    }
    if (currentFrame != null) {
        val displayedPosition = currentFrame.positionMillis
        val timing = currentFrame.presentationTimeUs?.let { "decoded at ${it / 1_000} ms" }
            ?: "approximate frame"
        Text("Frame at ${displayedPosition / 1_000}.${displayedPosition % 1_000 / 100}s ($timing)")
        if (loading) Text(if (analyzing) "Detecting fretboard…" else "Decoding next frame…")
        if (!failed && !loading) {
            Text(guideStatus(currentFrame.region, chord))
            if (nextPosition == null) Text("End of recording")
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                enabled = requestedPosition > 0,
                onClick = {
                    playing = false
                    requestedPosition = (requestedPosition - recordingSampleMillis).coerceAtLeast(0)
                }
            ) { Text("Back 0.2 s") }
            TextButton(
                enabled = playing || (!loading && !failed && nextPosition != null),
                onClick = { playing = !playing }
            ) { Text(if (playing) "Pause" else "Play") }
            Button(
                enabled = nextPosition != null,
                onClick = {
                    val next = requestedPosition + recordingSampleMillis
                    val duration = durationMillis
                    if (duration == null || next < duration) {
                        playing = false
                        requestedPosition = next
                    }
                }
            ) { Text("Next 0.2 s") }
        }
    }
}

@Composable
private fun FrontCameraPreview(chord: String, modifier: Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    var error by remember { mutableStateOf<String?>(null) }
    var fretboard by remember { mutableStateOf<FretboardRegion?>(null) }

    LaunchedEffect(lifecycleOwner, previewView) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val tracker = FretboardTracker()
            val nutTracker = GuitarNutTracker()
            try {
                while (true) {
                    val frame = if (previewView.previewStreamState.value == PreviewView.StreamState.STREAMING) {
                        previewView.bitmap
                    } else {
                        null
                    }
                    val detection = frame?.let {
                        withContext(Dispatchers.Default) { detectPreviewFrame(it, tracker, nutTracker) }
                    }
                    fretboard = detection
                    if (frame == null) {
                        tracker.reset()
                        nutTracker.reset()
                    }
                    delay(250)
                }
            } finally {
                fretboard = null
            }
        }
    }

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

    val message = error
    if (message == null) {
        Box(modifier = modifier) {
            AndroidView(factory = { previewView }, modifier = Modifier.matchParentSize())
            FretboardOverlay(fretboard, chord, Modifier.matchParentSize())
            Text(
                guideStatus(fretboard, chord),
                modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp),
                color = Color.White
            )
        }
    } else {
        Text(message, modifier = modifier)
    }
}

@Composable
private fun FretboardOverlay(region: FretboardRegion?, chord: String, modifier: Modifier) {
    if (region == null) return
    val dots = remember(chord, region) { chordFingerDots(chord, region) }
    val numberPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            textAlign = Paint.Align.CENTER
        }
    }
    Canvas(modifier) {
        val outline = Path()
        val first = region.corners.first()
        outline.moveTo(first.x * size.width, first.y * size.height)
        for (corner in region.corners.drop(1)) {
            outline.lineTo(corner.x * size.width, corner.y * size.height)
        }
        outline.close()
        drawPath(outline, color = Color.Green, style = Stroke(width = 2.dp.toPx()))
        region.nut?.let { nut ->
            drawLine(
                color = if (nut.tracked) Color.Yellow else Color.Cyan,
                start = Offset(nut.first.x * size.width, nut.first.y * size.height),
                end = Offset(nut.second.x * size.width, nut.second.y * size.height),
                strokeWidth = 4.dp.toPx()
            )
        }
        for (dot in dots) {
            val center = Offset(dot.point.x * size.width, dot.point.y * size.height)
            val radius = 9.dp.toPx()
            drawCircle(Color.Black, radius + 1.dp.toPx(), center)
            drawCircle(Color.Yellow, radius, center)
            numberPaint.textSize = 12.dp.toPx()
            val baseline = center.y - (numberPaint.ascent() + numberPaint.descent()) / 2
            drawIntoCanvas { it.nativeCanvas.drawText(dot.finger.toString(), center.x, baseline, numberPaint) }
        }
    }
}

private fun guideStatus(region: FretboardRegion?, chord: String): String {
    if (region == null || chordFingerDots(chord, region).isEmpty()) {
        return "Keep the first three frets in view."
    }
    return if (region.nut == null) "Estimated finger positions" else "Finger positions for $chord"
}

private fun detectPreviewFrame(
    frame: Bitmap,
    tracker: FretboardTracker,
    nutTracker: GuitarNutTracker
): FretboardRegion? {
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
    return tracker.update(detection?.copy(nut = nut))?.copy(nut = nut)
}
